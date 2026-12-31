package com.ares.ewe.presentation.viewmodel.update

import androidx.lifecycle.ViewModel
import com.ares.ewe.data.repository.PlayUpdates
import com.ares.ewe.data.repository.RequiredUpdateChecker
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class RequiredUpdateViewModel @Inject constructor(
    private val checker: RequiredUpdateChecker,
    private val playUpdates: PlayUpdates,
) : ViewModel() {
    val isRequired: StateFlow<Boolean> = checker.isRequired
    val updateManager: AppUpdateManager get() = playUpdates.manager

    fun refresh() = checker.refresh()

    suspend fun updateInfo(): AppUpdateInfo? = playUpdates.info()
}
