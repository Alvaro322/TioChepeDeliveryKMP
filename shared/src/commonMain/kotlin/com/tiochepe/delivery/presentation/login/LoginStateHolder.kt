package com.tiochepe.delivery.presentation.login

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.domain.usecase.CerrarSesionUseCase
import com.tiochepe.delivery.domain.usecase.EnviarRecuperacionContrasenaUseCase
import com.tiochepe.delivery.domain.usecase.IniciarSesionUseCase
import com.tiochepe.delivery.domain.usecase.RestaurarSesionUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.session.SessionRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LoginStateHolder(
    private val iniciarSesion: IniciarSesionUseCase,
    private val enviarRecuperacionContrasena: EnviarRecuperacionContrasenaUseCase,
    private val restaurarSesion: RestaurarSesionUseCase,
    private val cerrarSesion: CerrarSesionUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) {
    private val _state = MutableStateFlow(LoginScreenState())
    val state: StateFlow<LoginScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<LoginEffect>()
    val effects: SharedFlow<LoginEffect> = _effects.asSharedFlow()

    fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.EmailChanged -> updateEmail(event.value)
            is LoginEvent.PasswordChanged -> updatePassword(event.value)
            is LoginEvent.AcceptRegisteredSession -> acceptRegisteredSession(event.session)
            LoginEvent.Submit -> submit()
            is LoginEvent.PerfilActualizado -> updateSessionProfile(event.nombre, event.telefono)
            LoginEvent.ForgotPassword -> forgotPassword()
            LoginEvent.RestoreSession -> restoreSession()
            LoginEvent.SignOut -> signOut()
        }
    }

    private fun updateEmail(value: String) {
        if (_state.value.isBusy) return
        _state.update {
            it.copy(
                email = value,
                emailError = null,
                authState = clearError(it.authState),
                passwordResetState = clearError(it.passwordResetState)
            )
        }
    }

    private fun updatePassword(value: String) {
        if (_state.value.isBusy) return
        _state.update {
            it.copy(
                password = value,
                passwordError = null,
                authState = clearError(it.authState)
            )
        }
    }

    private fun updateSessionProfile(nombre: String, telefono: String) {
        _state.update { current ->
            val authenticated = current.sessionState as? SessionState.Authenticated ?: return@update current
            val session = authenticated.session.copy(nombre = nombre, telefono = telefono)
            current.copy(sessionState = SessionState.Authenticated(session), authState = UiState.Success(session))
        }
    }

    private fun acceptRegisteredSession(session: AuthSession) {
        if (_state.value.isBusy) return
        scope.launch { acceptSession(session) }
    }

    private fun submit() {
        if (_state.value.isBusy) {
            scope.launch { _effects.emit(LoginEffect.ShowMessage("Hay una operaci\u00F3n en progreso.")) }
            return
        }
        val current = _state.value
        val email = current.email.trim()
        val password = current.password
        val emailError = validateEmail(email)
        val passwordError = validatePassword(password)
        if (emailError != null || passwordError != null) {
            _state.update {
                it.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    authState = UiState.Idle
                )
            }
            return
        }

        scope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    authState = UiState.Loading,
                    passwordResetState = UiState.Idle,
                    sessionState = SessionState.Checking
                )
            }
            when (val result = safeResult { iniciarSesion(email, password) }) {
                is AppResult.Success -> acceptSession(result.data)
                is AppResult.Failure -> if (result.error == AppError.MissingProfile) askToCompleteProfile() else rejectSession(result.error)
            }
        }
    }

    private fun forgotPassword() {
        if (_state.value.isBusy) {
            scope.launch { _effects.emit(LoginEffect.ShowMessage("Hay una operaci\u00F3n en progreso.")) }
            return
        }
        val email = _state.value.email.trim()
        val emailError = validateEmail(email)
        if (emailError != null) {
            _state.update { it.copy(emailError = emailError, passwordResetState = UiState.Idle) }
            return
        }

        scope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    passwordResetState = UiState.Loading,
                    authState = clearError(it.authState)
                )
            }
            when (val result = safeResult { enviarRecuperacionContrasena(email) }) {
                is AppResult.Success -> acceptPasswordReset()
                is AppResult.Failure -> {
                    if (result.error == AppError.InvalidCredentials) {
                        acceptPasswordReset()
                    } else {
                        rejectPasswordReset(result.error)
                    }
                }
            }
        }
    }

    private fun restoreSession() {
        if (_state.value.isBusy) return
        scope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    authState = UiState.Loading,
                    passwordResetState = UiState.Idle,
                    sessionState = SessionState.Checking,
                    password = ""
                )
            }
            when (val result = safeResult { restaurarSesion() }) {
                is AppResult.Success -> acceptSession(result.data)
                is AppResult.Failure -> {
                    if (result.error == AppError.SessionExpired) {
                        _state.update {
                            LoginScreenState(
                                email = it.email,
                                sessionState = SessionState.Unauthenticated,
                                authState = UiState.Idle
                            )
                        }
                    } else if (result.error == AppError.MissingProfile) {
                        askToCompleteProfile()
                    } else {
                        rejectSession(result.error)
                    }
                }
            }
        }
    }

    private fun signOut() {
        if (_state.value.isBusy) {
            scope.launch { _effects.emit(LoginEffect.ShowMessage("Hay una operaci\u00F3n en progreso.")) }
            return
        }
        scope.launch {
            _state.update {
                it.copy(
                    isBusy = true,
                    authState = UiState.Loading,
                    passwordResetState = UiState.Idle,
                    password = ""
                )
            }
            when (val result = safeResult { cerrarSesion() }) {
                is AppResult.Success -> {
                    _state.value = LoginScreenState()
                    _effects.emit(LoginEffect.SessionClosed)
                    _effects.emit(LoginEffect.ShowMessage("Sesi\u00F3n cerrada."))
                }
                is AppResult.Failure -> rejectSession(result.error)
            }
        }
    }

    private suspend fun acceptSession(session: AuthSession) {
        _state.update {
            it.copy(
                password = "",
                emailError = null,
                passwordError = null,
                sessionState = SessionState.Authenticated(session),
                authState = UiState.Success(session),
                passwordResetState = UiState.Idle,
                perfilPendiente = false,
                isBusy = false
            )
        }
        _effects.emit(LoginEffect.NavigateToModule(SessionRouter.moduleFor(session.rol)))
    }

    /** M7: la sesion de Auth sigue abierta; App muestra "Completa tu perfil" (o Cancelar = SignOut). */
    private suspend fun askToCompleteProfile() {
        _state.update {
            it.copy(
                password = "",
                sessionState = SessionState.Unauthenticated,
                authState = UiState.Idle,
                passwordResetState = UiState.Idle,
                perfilPendiente = true,
                isBusy = false
            )
        }
        _effects.emit(LoginEffect.ShowMessage(PERFIL_PENDIENTE_MESSAGE))
    }

    private suspend fun acceptPasswordReset() {
        _state.update {
            it.copy(
                emailError = null,
                passwordResetState = UiState.Success(Unit),
                isBusy = false
            )
        }
        _effects.emit(LoginEffect.ShowMessage(PASSWORD_RESET_SENT_MESSAGE))
    }

    private suspend fun rejectPasswordReset(error: AppError) {
        _state.update {
            it.copy(
                passwordResetState = UiState.Error(error, canRetry = false),
                isBusy = false
            )
        }
        _effects.emit(LoginEffect.ShowMessage(error.toUserMessage()))
    }

    private suspend fun rejectSession(error: AppError) {
        _state.update {
            it.copy(
                password = "",
                sessionState = SessionState.Unauthenticated,
                authState = UiState.Error(error, canRetry = false),
                passwordResetState = UiState.Idle,
                isBusy = false
            )
        }
        _effects.emit(LoginEffect.ShowMessage(error.toUserMessage()))
    }

    private fun validateEmail(email: String): String? = when {
        email.isBlank() -> "Ingresa el correo."
        !email.contains("@") || !email.substringAfter("@").contains(".") -> "Ingresa un correo v\u00E1lido."
        else -> null
    }

    private fun validatePassword(password: String): String? = when {
        password.isBlank() -> "Ingresa la contrase\u00F1a."
        else -> null
    }

    private fun <T> clearError(state: UiState<T>): UiState<T> {
        return if (state is UiState.Error) UiState.Idle else state
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }

    private companion object {
        const val PERFIL_PENDIENTE_MESSAGE = "Tu registro quedó incompleto. Completa tu perfil para continuar."
        const val PASSWORD_RESET_SENT_MESSAGE = "Si el correo est\u00E1 registrado, recibir\u00E1s un enlace para restablecer tu contrase\u00F1a."
    }
}
