package com.ares.ewe.domain.repository

import com.ares.ewe.domain.model.FavoriteProduct
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow

interface FavoritesRepository {
    val favorites: Flow<List<FavoriteProduct>>

    /** No se pudo guardar un cambio y el corazón volvió a como estaba. */
    val saveErrors: SharedFlow<String>

    fun isFavorite(productId: String): Flow<Boolean>
    fun toggleFavorite(product: FavoriteProduct)

    /** Trae la lista de la cuenta. Sin sesión no hace nada. */
    fun refresh()

    /** Antes de cerrar sesión a mano: sube lo que aún no llega a la cuenta, porque al salir se borra del teléfono. */
    suspend fun syncBeforeLogout()
}
