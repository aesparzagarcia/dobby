package com.ares.ewe.data.repository

import android.os.SystemClock
import com.ares.ewe.data.remote.api.DobbyApi
import com.ares.ewe.domain.model.ServiceNotice
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

private const val REPEAT_INTERVAL_MS = 30 * 60_000L

/** Aviso al abrir la app o volver a ella (p. ej. sin repartidores). Se repite solo después de 30 min. */
@Singleton
class ServiceNoticeChecker @Inject constructor(
    private val api: DobbyApi,
) {
    private var lastNoticeAt: Long? = null

    /** Null si no hay aviso, si ya se mostró hace poco o si la consulta falla. */
    suspend fun check(): ServiceNotice? {
        val last = lastNoticeAt
        if (last != null && SystemClock.elapsedRealtime() - last < REPEAT_INTERVAL_MS) return null
        val response = try {
            api.getServiceNotice()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }
        val notice = response.notice ?: return null
        val title = notice.title ?: return null
        val message = notice.message ?: return null
        lastNoticeAt = SystemClock.elapsedRealtime()
        return ServiceNotice(title, message)
    }
}
