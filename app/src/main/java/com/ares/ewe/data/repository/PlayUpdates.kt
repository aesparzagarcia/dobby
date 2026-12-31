package com.ares.ewe.data.repository

import android.content.Context
import android.os.SystemClock
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

private const val STORE_CHECK_INTERVAL_MS = 60 * 60_000L
private const val PROMPT_INTERVAL_MS = 24 * 60 * 60_000L
private const val INFO_TIMEOUT_MS = 8_000L
private const val KEY_LAST_PROMPT = "last_prompt_at"

/** Actualizaciones de Google Play. Solo responde si la app se instaló desde Play. */
@Singleton
class PlayUpdates @Inject constructor(
    @ApplicationContext context: Context,
) {
    val manager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    private val prefs = context.getSharedPreferences("app_update", Context.MODE_PRIVATE)
    private var lastStoreCheckAt: Long? = null

    private val _readyToInstall = MutableStateFlow(false)
    /** La versión nueva ya se descargó y falta reiniciar la app. */
    val readyToInstall: StateFlow<Boolean> = _readyToInstall.asStateFlow()

    private val listener = InstallStateUpdatedListener { state ->
        if (state.installStatus() == InstallStatus.DOWNLOADED) _readyToInstall.value = true
    }

    init {
        manager.registerListener(listener)
    }

    /** Null si la consulta falla, tarda o la app no viene de Play. */
    suspend fun info(): AppUpdateInfo? = try {
        withTimeoutOrNull(INFO_TIMEOUT_MS) { manager.appUpdateInfo.await() }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /** Actualización opcional para ofrecer ahora, máximo una vez al día. */
    suspend fun findOptional(): AppUpdateInfo? {
        val last = lastStoreCheckAt
        if (last != null && SystemClock.elapsedRealtime() - last < STORE_CHECK_INTERVAL_MS) return null
        val info = info() ?: return null
        lastStoreCheckAt = SystemClock.elapsedRealtime()
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            _readyToInstall.value = true
            return null
        }
        if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) return null
        if (!info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)) return null
        val now = System.currentTimeMillis()
        if (now - prefs.getLong(KEY_LAST_PROMPT, 0L) in 0 until PROMPT_INTERVAL_MS) return null
        prefs.edit().putLong(KEY_LAST_PROMPT, now).apply()
        return info
    }

    /** Reinicia la app con la versión nueva. */
    fun install() {
        _readyToInstall.value = false
        manager.completeUpdate()
    }

    fun postponeInstall() {
        _readyToInstall.value = false
    }
}
