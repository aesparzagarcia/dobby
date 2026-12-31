package com.ares.ewe.presentation.viewmodel.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ares.ewe.data.repository.PlayUpdates
import com.ares.ewe.data.repository.ServiceNoticeChecker
import com.ares.ewe.domain.model.ServiceNotice
import com.ares.ewe.domain.repository.AuthRepository
import com.ares.ewe.domain.repository.FavoritesRepository
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val serviceNoticeChecker: ServiceNoticeChecker,
    private val favoritesRepository: FavoritesRepository,
    private val playUpdates: PlayUpdates,
) : ViewModel() {

    private val _serviceNotice = MutableStateFlow<ServiceNotice?>(null)
    val serviceNotice: StateFlow<ServiceNotice?> = _serviceNotice.asStateFlow()
    private var noticeJob: Job? = null

    private val _updateToOffer = MutableStateFlow<AppUpdateInfo?>(null)
    val updateToOffer: StateFlow<AppUpdateInfo?> = _updateToOffer.asStateFlow()
    val updateReadyToInstall: StateFlow<Boolean> = playUpdates.readyToInstall
    val updateManager: AppUpdateManager get() = playUpdates.manager

    /** Un solo aviso a la vez: si hay uno del servicio, el de actualización espera. */
    fun checkNotices() {
        if (noticeJob?.isActive == true) return
        noticeJob = viewModelScope.launch {
            serviceNoticeChecker.check()?.let { _serviceNotice.value = it }
            if (_serviceNotice.value == null) {
                playUpdates.findOptional()?.let { _updateToOffer.value = it }
            }
        }
    }

    fun refreshFavorites() = favoritesRepository.refresh()

    fun dismissServiceNotice() {
        _serviceNotice.value = null
    }

    fun onUpdateOffered() {
        _updateToOffer.value = null
    }

    fun installUpdate() = playUpdates.install()

    fun postponeUpdate() = playUpdates.postponeInstall()

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            if (authRepository.isLoggedIn.first()) {
                favoritesRepository.syncBeforeLogout()
                authRepository.logout()
            }
            onLoggedOut()
        }
    }
}
