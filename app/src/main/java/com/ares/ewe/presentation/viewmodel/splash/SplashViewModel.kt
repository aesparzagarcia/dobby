package com.ares.ewe.presentation.viewmodel.splash

import androidx.lifecycle.ViewModel
import com.ares.ewe.data.repository.RequiredUpdateChecker
import com.ares.ewe.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val requiredUpdateChecker: RequiredUpdateChecker,
) : ViewModel() {

    /** Always open Home (guest browse). Sync session when already logged in. */
    suspend fun shouldOpenHomeAfterSplash(): Boolean = coroutineScope {
        // En paralelo con lo demás, para no alargar el splash.
        val versionCheck = async { requiredUpdateChecker.awaitCheck(VERSION_WAIT_MS) }
        delay(MIN_SPLASH_MS)
        if (authRepository.isLoggedIn.first()) {
            authRepository.syncSessionAtLaunch()
        }
        versionCheck.await()
        true
    }

    private companion object {
        const val MIN_SPLASH_MS = 800L
        const val VERSION_WAIT_MS = 2_000L
    }
}
