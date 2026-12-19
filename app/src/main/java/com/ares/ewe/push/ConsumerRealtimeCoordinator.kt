package com.ares.ewe.push

import com.ares.ewe.data.local.datastore.SessionManager
import com.ares.ewe.data.session.SessionEventBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsumerRealtimeCoordinator @Inject constructor(
    private val sessionManager: SessionManager,
    private val sessionEventBus: SessionEventBus,
    private val consumerFirebaseAuth: ConsumerFirebaseAuth,
    private val pushTokenRegistrar: PushTokenRegistrar,
    private val orderRealtimeListener: ConsumerOrderRealtimeListener,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    init {
        // La cuenta se abrió en otro dispositivo: este deja de escuchar sus pedidos.
        scope.launch {
            sessionEventBus.sessionReplaced.collect { replaced ->
                if (replaced) {
                    orderRealtimeListener.stop()
                    consumerFirebaseAuth.signOut()
                }
            }
        }
    }

    fun onSessionReady() {
        scope.launch {
            if (!sessionManager.isLoggedIn.first()) return@launch
            consumerFirebaseAuth.signInWithBackendToken()
            pushTokenRegistrar.registerCurrentToken()
            orderRealtimeListener.start()
        }
    }

    /**
     * After background, re-attach Firestore and wake UI collectors.
     * Needed because system tray FCM often skips [onMessageReceived], so the bus never fires.
     */
    fun resumeAfterBackground() {
        scope.launch {
            if (!sessionManager.isLoggedIn.first()) return@launch
            consumerFirebaseAuth.signInWithBackendToken()
            orderRealtimeListener.resume()
        }
    }

    fun onLogout() {
        orderRealtimeListener.stop()
        consumerFirebaseAuth.signOut()
        scope.launch {
            pushTokenRegistrar.unregisterOnServer()
        }
    }
}
