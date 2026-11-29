package com.tiochepe.delivery.presentation.register

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.usecase.RegistrarClienteUseCase
import com.tiochepe.delivery.domain.usecase.ValidarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.ValidarTelefonoUseCase
import com.tiochepe.delivery.presentation.UiState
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

class RegisterStateHolder(
    private val registrarCliente: RegistrarClienteUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) {
    private val _state = MutableStateFlow(RegisterState())
    val state: StateFlow<RegisterState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RegisterEffect>()
    val effects: SharedFlow<RegisterEffect> = _effects.asSharedFlow()

    fun onEvent(event: RegisterEvent) {
        when (event) {
            is RegisterEvent.NombreChanged -> updateIfIdle { copy(nombre = event.value, nombreError = null, submitState = clearError(submitState)) }
            is RegisterEvent.CorreoChanged -> updateIfIdle { copy(correo = event.value, correoError = null, submitState = clearError(submitState)) }
            is RegisterEvent.TelefonoChanged -> updateIfIdle { copy(telefono = event.value.filter { char -> char.isDigit() }.take(9), telefonoError = null, submitState = clearError(submitState)) }
            is RegisterEvent.PasswordChanged -> updateIfIdle { copy(password = event.value, passwordError = null, submitState = clearError(submitState)) }
            is RegisterEvent.ConfirmPasswordChanged -> updateIfIdle { copy(confirmPassword = event.value, confirmPasswordError = null, submitState = clearError(submitState)) }
            RegisterEvent.Submit -> submit()
            RegisterEvent.Reset -> reset()
        }
    }

    private fun updateIfIdle(reducer: RegisterState.() -> RegisterState) {
        if (_state.value.isBusy) return
        _state.update { it.reducer() }
    }

    private fun submit() {
        if (_state.value.isBusy) {
            scope.launch { _effects.emit(RegisterEffect.ShowMessage("Hay una operación en progreso.")) }
            return
        }
        val current = _state.value
        val nombreError = validateNombre(current.nombre)
        val correoError = validateCorreo(current.correo)
        val telefonoError = validateTelefono(current.telefono)
        val passwordError = validatePassword(current.password)
        val confirmPasswordError = validateConfirmPassword(current.password, current.confirmPassword)
        if (listOf(nombreError, correoError, telefonoError, passwordError, confirmPasswordError).any { it != null }) {
            _state.update {
                it.copy(
                    nombreError = nombreError,
                    correoError = correoError,
                    telefonoError = telefonoError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    submitState = UiState.Idle
                )
            }
            return
        }

        scope.launch {
            _state.update { it.copy(isBusy = true, submitState = UiState.Loading) }
            when (val result = safeResult {
                registrarCliente(
                    nombre = current.nombre,
                    correo = current.correo,
                    telefono = current.telefono,
                    password = current.password
                )
            }) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            password = "",
                            confirmPassword = "",
                            submitState = UiState.Success(result.data),
                            isBusy = false
                        )
                    }
                    _effects.emit(RegisterEffect.ShowMessage("Cliente registrado correctamente."))
                    _effects.emit(RegisterEffect.Registered(result.data))
                }
                is AppResult.Failure -> {
                    _state.update {
                        it.copy(
                            password = "",
                            confirmPassword = "",
                            submitState = UiState.Error(result.error, canRetry = false),
                            isBusy = false
                        )
                    }
                    _effects.emit(RegisterEffect.ShowMessage(result.error.toUserMessage()))
                }
            }
        }
    }

    private fun reset() {
        if (_state.value.isBusy) return
        _state.value = RegisterState()
    }

    private fun validateNombre(value: String): String? {
        return ValidarPerfilUseCase()(value, telefono = "").nombre
    }

    private fun validateCorreo(value: String): String? {
        val email = value.trim()
        return when {
            email.isBlank() -> "Ingresa el correo."
            !email.contains("@") || !email.substringAfter("@").contains(".") -> "Ingresa un correo válido."
            else -> null
        }
    }

    private fun validateTelefono(value: String): String? {
        return ValidarTelefonoUseCase()(value)
    }

    private fun validatePassword(value: String): String? {
        val hasUpper = value.any { it.isUpperCase() }
        val hasLower = value.any { it.isLowerCase() }
        val hasDigit = value.any { it.isDigit() }
        return if (value.length < 8 || !hasUpper || !hasLower || !hasDigit) {
            "La contraseña debe tener al menos 8 caracteres, mayúscula, minúscula y número."
        } else {
            null
        }
    }

    private fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isBlank() -> "Confirma la contraseña."
            confirmPassword != password -> "Las contraseñas no coinciden."
            else -> null
        }
    }

    private fun clearError(state: UiState<AuthSession>): UiState<AuthSession> {
        return if (state is UiState.Error) UiState.Idle else state
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }
}
