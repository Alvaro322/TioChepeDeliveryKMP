package com.tiochepe.delivery.presentation.login

import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.app.DemoModule

data class LoginScreenState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val sessionState: SessionState = SessionState.Unauthenticated,
    val authState: UiState<AuthSession> = UiState.Idle,
    val passwordResetState: UiState<Unit> = UiState.Idle,
    /** M7: hay cuenta Auth pero falta usuarios/{uid}; la app muestra "Completa tu perfil". */
    val perfilPendiente: Boolean = false,
    val isBusy: Boolean = false
)

sealed interface LoginEvent {
    data class EmailChanged(val value: String) : LoginEvent
    data class PasswordChanged(val value: String) : LoginEvent
    data class AcceptRegisteredSession(val session: AuthSession) : LoginEvent
    data object Submit : LoginEvent
    /** M7: el cliente edito su perfil; actualiza la sesion sin navegar. */
    data class PerfilActualizado(val nombre: String, val telefono: String) : LoginEvent
    data object ForgotPassword : LoginEvent
    data object RestoreSession : LoginEvent
    data object SignOut : LoginEvent
}

sealed interface LoginEffect {
    data class ShowMessage(val message: String) : LoginEffect
    data class NavigateToModule(val module: DemoModule) : LoginEffect
    data object SessionClosed : LoginEffect
}
