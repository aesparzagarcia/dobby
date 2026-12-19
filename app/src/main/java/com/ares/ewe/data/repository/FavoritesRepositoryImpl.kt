package com.ares.ewe.data.repository

import com.ares.ewe.core.util.normalizeImageUrlForStorage
import com.ares.ewe.core.util.toDisplayImageUrl
import com.ares.ewe.data.local.dao.FavoriteProductDao
import com.ares.ewe.data.local.datastore.SessionManager
import com.ares.ewe.data.local.entity.FavoriteProductEntity
import com.ares.ewe.data.remote.api.DobbyApi
import com.ares.ewe.data.remote.model.FavoriteProductDto
import com.ares.ewe.data.remote.model.FavoritesSyncRequest
import com.ares.ewe.di.ApplicationScope
import com.ares.ewe.domain.model.FavoriteProduct
import com.ares.ewe.domain.repository.FavoritesRepository
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Con sesión, los favoritos viven en la API (`app/me/favorites`) y el teléfono guarda una copia.
 * Sin sesión, viven solo en el teléfono y se suben al entrar.
 */
@Singleton
class FavoritesRepositoryImpl @Inject constructor(
    private val favoriteProductDao: FavoriteProductDao,
    private val api: DobbyApi,
    private val sessionManager: SessionManager,
    @ApplicationScope private val scope: CoroutineScope,
) : FavoritesRepository {

    /**
     * Toques al corazón que la API aún no confirma, por producto.
     * [confirmed] es lo último que se sabe que tiene el servidor; a eso se regresa si falla.
     */
    private class PendingToggle(
        val original: FavoriteProductEntity,
        var confirmed: Boolean,
        var count: Int = 0,
    )

    /** Protege la copia local y [pending]. */
    private val stateMutex = Mutex()
    private val pending = mutableMapOf<String, PendingToggle>()
    private var pendingEpoch = 0

    /** Las peticiones van de una en una para que un toque nunca se adelante a otro. */
    private val requests = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val refreshQueued = AtomicBoolean(false)

    private val _saveErrors = MutableSharedFlow<String>(extraBufferCapacity = 1)
    override val saveErrors: SharedFlow<String> = _saveErrors.asSharedFlow()

    override val favorites: Flow<List<FavoriteProduct>> = favoriteProductDao.getAll().map { list ->
        list.map { it.toDomain() }
    }

    init {
        scope.launch {
            for (request in requests) {
                try {
                    request()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Un fallo no debe detener la cola.
                }
            }
        }
    }

    override fun isFavorite(productId: String): Flow<Boolean> = favoriteProductDao.isFavorite(productId)

    override fun toggleFavorite(product: FavoriteProduct) {
        // UNDISPATCHED: dos toques seguidos toman el candado en el orden en que se dieron.
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            stateMutex.withLock {
                val epoch = sessionManager.sessionEpoch
                val hadSession = sessionManager.isLoggedIn.first()
                val productId = product.productId
                val existing = favoriteProductDao.getById(productId)
                val isAdding = existing == null
                val entity = existing ?: product.toEntity()
                setLocal(entity, favorite = isAdding)

                if (!hadSession) return@withLock
                if (!isCurrent(epoch)) {
                    // La sesión se cerró durante el toque: no dejar el favorito de esa cuenta.
                    favoriteProductDao.deleteById(productId)
                    return@withLock
                }
                dropPendingOfOtherSession(epoch)
                pending.getOrPut(productId) { PendingToggle(entity, confirmed = !isAdding) }.count++
                requests.trySend { sendToggle(productId, isAdding, epoch) }
            }
        }
    }

    override fun refresh() {
        if (!refreshQueued.compareAndSet(false, true)) return
        requests.trySend {
            refreshQueued.set(false)
            loadFromServer()
        }
    }

    override suspend fun syncBeforeLogout() {
        if (sessionManager.favoritesSynced()) return
        val done = CompletableDeferred<Unit>()
        requests.trySend {
            try {
                loadFromServer()
            } finally {
                done.complete(Unit)
            }
        }
        done.await()
    }

    private suspend fun sendToggle(productId: String, isAdding: Boolean, epoch: Int) {
        if (!isCurrent(epoch)) return
        val succeeded = try {
            val response = if (isAdding) api.addFavorite(productId) else api.removeFavorite(productId)
            response.isSuccessful
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }

        stateMutex.withLock {
            if (!isCurrent(epoch)) return
            val entry = pending[productId] ?: return
            entry.count--
            if (succeeded) entry.confirmed = isAdding
            if (entry.count > 0) return
            pending.remove(productId)
            val isFavoriteNow = favoriteProductDao.getById(productId) != null
            if (!succeeded && isFavoriteNow != entry.confirmed) {
                setLocal(entry.original, favorite = entry.confirmed)
                _saveErrors.tryEmit(SAVE_ERROR)
            }
        }
    }

    /** La primera vez después de entrar, antes sube lo que había en el teléfono. */
    private suspend fun loadFromServer() {
        val epoch = sessionManager.sessionEpoch
        if (!isCurrent(epoch)) return
        // Si falla se queda la copia del teléfono y se intenta otra vez en la siguiente carga.
        val list = if (sessionManager.favoritesSynced()) {
            api.getFavorites()
        } else {
            val ids = stateMutex.withLock { favoriteProductDao.getAllOnce().map { it.productId } }
            api.syncFavorites(FavoritesSyncRequest(ids))
        }

        stateMutex.withLock {
            if (!isCurrent(epoch)) return
            dropPendingOfOtherSession(epoch)
            sessionManager.setFavoritesSynced(true)
            // Con toques en camino esta lista todavía no los refleja.
            if (pending.isEmpty()) {
                val now = System.currentTimeMillis()
                favoriteProductDao.replaceAll(list.mapIndexed { index, dto -> dto.toEntity(createdAt = now - index) })
            }
            if (!isCurrent(epoch)) {
                // La sesión se cerró mientras se guardaba: no dejar datos de esa cuenta.
                favoriteProductDao.deleteAll()
                sessionManager.setFavoritesSynced(false)
            }
        }
    }

    private suspend fun isCurrent(epoch: Int): Boolean =
        epoch == sessionManager.sessionEpoch && sessionManager.isLoggedIn.first()

    private fun dropPendingOfOtherSession(epoch: Int) {
        if (pendingEpoch == epoch) return
        pending.clear()
        pendingEpoch = epoch
    }

    private suspend fun setLocal(entity: FavoriteProductEntity, favorite: Boolean) {
        if (favorite) favoriteProductDao.upsert(entity) else favoriteProductDao.deleteById(entity.productId)
    }

    private companion object {
        const val SAVE_ERROR =
            "No se pudo guardar el cambio en tus favoritos. Revisa tu conexión e intenta de nuevo."
    }
}

private fun FavoriteProduct.toEntity() = FavoriteProductEntity(
    productId = productId,
    name = name,
    price = price,
    imageUrl = imageUrl.normalizeImageUrlForStorage(),
    rate = rate,
    hasPromotion = hasPromotion,
    discount = discount,
)

private fun FavoriteProductDto.toEntity(createdAt: Long) = FavoriteProductEntity(
    productId = id,
    name = name,
    price = price,
    imageUrl = imageUrl.normalizeImageUrlForStorage(),
    rate = rate,
    hasPromotion = hasPromotion,
    discount = discount,
    createdAt = createdAt,
)

private fun FavoriteProductEntity.toDomain() = FavoriteProduct(
    productId = productId,
    name = name,
    price = price,
    imageUrl = imageUrl.toDisplayImageUrl(),
    rate = rate,
    hasPromotion = hasPromotion,
    discount = discount,
)
