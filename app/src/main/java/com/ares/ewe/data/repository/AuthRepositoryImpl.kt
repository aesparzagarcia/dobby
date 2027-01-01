package com.ares.ewe.data.repository

import com.ares.ewe.core.network.toUserFacingMessage
import com.ares.ewe.data.local.datastore.SessionManager
import com.ares.ewe.data.session.SessionEventBus
import com.ares.ewe.data.remote.api.DobbyApi
import com.ares.ewe.data.remote.model.AppRefreshRequest
import com.ares.ewe.data.remote.model.CompleteRegistrationRequest
import com.ares.ewe.data.remote.model.RequestOtpRequest
import com.ares.ewe.data.remote.model.VerifyOtpRequest
import com.ares.ewe.domain.model.AuthResult
import com.ares.ewe.domain.model.OtpRequestResult
import com.ares.ewe.domain.model.VerifyOtpOutcome
import com.ares.ewe.domain.repository.AuthRepository
import com.ares.ewe.data.remote.ConsumerLaunchRefreshOutcome
import com.ares.ewe.data.remote.ConsumerTokenRefreshService
import com.ares.ewe.di.ApplicationScope
import com.ares.ewe.push.ConsumerRealtimeCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val api: DobbyApi,
    private val sessionManager: SessionManager,
    private val consumerTokenRefreshService: ConsumerTokenRefreshService,
    private val sessionEventBus: SessionEventBus,
    private val consumerRealtimeCoordinator: ConsumerRealtimeCoordinator,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : AuthRepository {

    /** Set after OTP verify when the user must complete registration; consumed on submit. */
    @Volatile
    private var pendingRegistrationToken: String? = null

    override val isLoggedIn: Flow<Boolean> = sessionManager.isLoggedIn

    override suspend fun requestOtp(phone: String): AuthResult<OtpRequestResult> {
        return try {
            val response = api.requestOtp(RequestOtpRequest(phone = phone))
            AuthResult.Success(OtpRequestResult(userExists = response.userExists))
        } catch (e: Exception) {
            AuthResult.Error(e.toUserFacingMessage())
        }
    }

    override suspend fun verifyOtp(phone: String, code: String): AuthResult<VerifyOtpOutcome> {
        return try {
            val response = api.verifyOtp(VerifyOtpRequest(phone = phone, code = code))
            if (response.requiresRegistration) {
                val regToken = response.registrationToken?.trim().orEmpty()
                if (regToken.isEmpty()) {
                    return AuthResult.Error("Respuesta de verificación inválida")
                }
                pendingRegistrationToken = regToken
                AuthResult.Success(VerifyOtpOutcome.RequiresRegistration)
            } else {
                val access = response.token
                val refresh = response.refreshToken
                if (access.isNullOrBlank() || refresh.isNullOrBlank()) {
                    return AuthResult.Error("Respuesta de sesión inválida")
                }
                sessionManager.saveSession(access, refresh, response.user?.id)
                sessionEventBus.resetExpiredGate()
                applicationScope.launch { consumerRealtimeCoordinator.onSessionReady() }
                AuthResult.Success(VerifyOtpOutcome.LoggedIn)
            }
        } catch (e: Exception) {
            AuthResult.Error(e.toUserFacingMessage())
        }
    }

    override suspend fun completeRegistration(
        phone: String,
        name: String,
        lastName: String,
        email: String
    ): AuthResult<Unit> {
        return try {
            val regToken = pendingRegistrationToken?.trim().orEmpty()
            if (regToken.isEmpty()) {
                return AuthResult.Error("Debes verificar tu teléfono con el código OTP primero")
            }
            pendingRegistrationToken = null
            val response = api.completeRegistration(
                CompleteRegistrationRequest(
                    phone = phone,
                    name = name,
                    lastName = lastName,
                    email = email,
                    registrationToken = regToken
                )
            )
            val refresh = response.refreshToken
            if (refresh.isNullOrBlank()) {
                return AuthResult.Error("Respuesta de sesión inválida")
            }
            sessionManager.saveSession(response.token, refresh, response.user?.id)
            sessionEventBus.resetExpiredGate()
            applicationScope.launch { consumerRealtimeCoordinator.onSessionReady() }
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(e.toUserFacingMessage())
        }
    }

    override suspend fun logout() {
        // Antes de cerrar la sesión en el servidor: después ya no acepta este token.
        consumerRealtimeCoordinator.onLogout()
        try {
            val refresh = sessionManager.refreshToken.first()?.trim().orEmpty()
            if (refresh.isNotEmpty()) {
                api.logoutSession(AppRefreshRequest(refresh))
            }
        } catch (_: Exception) {
            // Best-effort server revoke; always clear local session.
        }
        sessionManager.clearSession()
    }

    override suspend fun deleteAccount(): AuthResult<Unit> {
        return try {
            val response = api.deleteAccount()
            if (!response.isSuccessful) {
                val msg = response.errorBody()?.string()?.takeIf { it.isNotBlank() }
                    ?: "No se pudo eliminar la cuenta"
                return AuthResult.Error(msg)
            }
            consumerRealtimeCoordinator.onLogout()
            sessionManager.clearSession()
            AuthResult.Success(Unit)
        } catch (e: Exception) {
            AuthResult.Error(e.toUserFacingMessage())
        }
    }

    override suspend fun syncSessionAtLaunch(): Boolean {
        if (!sessionManager.isLoggedIn.first()) return false
        return when (consumerTokenRefreshService.refreshStoredSession(sessionManager)) {
            ConsumerLaunchRefreshOutcome.SessionDead -> {
                sessionEventBus.requestSessionExpiredNotice()
                false
            }
            // Sin refresh: otra petición pudo cerrar la sesión mientras esta esperaba su turno.
            ConsumerLaunchRefreshOutcome.Skipped -> sessionManager.isLoggedIn.first()
            ConsumerLaunchRefreshOutcome.Refreshed,
            ConsumerLaunchRefreshOutcome.Unchanged -> true
        }.also { ok ->
            if (ok) applicationScope.launch { consumerRealtimeCoordinator.onSessionReady() }
        }
    }
}
