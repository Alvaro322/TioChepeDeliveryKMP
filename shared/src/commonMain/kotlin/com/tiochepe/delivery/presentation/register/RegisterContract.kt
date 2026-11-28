package com.tiochepe.delivery.presentation.register

import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.presentation.UiState

data class RegisterState(
    val nombre: String = "",
    val correo: String = "",
    val telefono: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val nombreError: String? = null,
    val correoError: String? = null,
    val telefonoError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val submitState: UiState<AuthSession> = UiState.Idle,
    val isBusy: Boolean = false
)

sealed interface RegisterEvent {
    data class NombreChanged(val value: String) : RegisterEvent
    data class CorreoChanged(val value: String) : RegisterEvent
    data class TelefonoChanged(val value: String) : RegisterEvent
    data class PasswordChanged(val value: String) : RegisterEvent
    data class ConfirmPasswordChanged(val value: String) : RegisterEvent
    data object Submit : RegisterEvent
    data object Reset : RegisterEvent
}

sealed interface RegisterEffect {
    data class ShowMessage(val message: String) : RegisterEffect
    data class Registered(val session: AuthSession) : RegisterEffect
}
