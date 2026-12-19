package com.ares.ewe.data.session

import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionEventBus @Inject constructor() {
    private val _sessionExpired = MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    private val _sessionReplaced = MutableStateFlow(false)

    /** La cuenta se abrió en otro dispositivo y falta mostrar el aviso. */
    val sessionReplaced: StateFlow<Boolean> = _sessionReplaced.asStateFlow()

    fun notifySessionReplaced() {
        _sessionReplaced.value = true
    }

    fun acknowledgeSessionReplaced() {
        _sessionReplaced.value = false
    }

    private val expiredEventPending = AtomicBoolean(false)

    /**
     * Emits at most once until [resetExpiredGate] runs (e.g. after a new login). Parallel 401s
     * otherwise fire this many times and re-trigger navigation.
     */
    fun notifySessionExpired() {
        if (expiredEventPending.compareAndSet(false, true)) {
            _sessionExpired.tryEmit(Unit)
        }
    }

    fun resetExpiredGate() {
        expiredEventPending.set(false)
    }
}
