package com.ares.ewe.data.repository

import android.os.SystemClock
import com.ares.ewe.BuildConfig
import com.ares.ewe.core.util.isVersionNewer
import com.ares.ewe.data.remote.api.DobbyApi
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

private const val CHECK_INTERVAL_MS = 10 * 60_000L

/**
 * Versión mínima que decide el backend. Si la consulta falla, el cliente sigue usando la app.
 * Tiene su propio scope para que la consulta termine aunque el splash ya se haya cerrado.
 */
@Singleton
class RequiredUpdateChecker @Inject constructor(
    private val api: DobbyApi,
    private val playUpdates: PlayUpdates,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private var lastCheckAt: Long? = null

    private val _isRequired = MutableStateFlow(false)
    /** La versión instalada ya no se puede usar. */
    val isRequired: StateFlow<Boolean> = _isRequired.asStateFlow()

    /** Al abrir la app y al volver a ella. Si ya está bloqueada siempre vuelve a consultar. */
    fun refresh() {
        if (job?.isActive == true) return
        val last = lastCheckAt
        val isRecent = last != null && SystemClock.elapsedRealtime() - last < CHECK_INTERVAL_MS
        if (isRecent && !_isRequired.value) return
        job = scope.launch { check() }
    }

    /** Para el splash: espera la respuesta máximo [timeoutMs]. Si llega después, igual se aplica. */
    suspend fun awaitCheck(timeoutMs: Long) {
        refresh()
        val current = job ?: return
        withTimeoutOrNull(timeoutMs) { current.join() }
    }

    private suspend fun check() {
        val minimum = try {
            api.getMinVersion().minVersion
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        lastCheckAt = SystemClock.elapsedRealtime()
        if (minimum == null || !isVersionNewer(minimum, than = BuildConfig.VERSION_NAME)) {
            _isRequired.value = false
            return
        }
        // Sin una versión nueva en la tienda, bloquear dejaría al cliente sin salida.
        val storeHasNoUpdate =
            playUpdates.info()?.updateAvailability() == UpdateAvailability.UPDATE_NOT_AVAILABLE
        _isRequired.value = !storeHasNoUpdate
    }
}
