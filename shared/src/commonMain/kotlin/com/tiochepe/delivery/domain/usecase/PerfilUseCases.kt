package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.UserRepository

/**
 * M7: la cuenta de Auth existe pero falta usuarios/{uid} (registro interrumpido).
 * Crea el perfil de cliente con el correo de la cuenta actual. No cierra la sesion si falla,
 * para que el usuario pueda reintentar o cancelar.
 */
class CompletarPerfilUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val validarPerfil: ValidarPerfilUseCase = ValidarPerfilUseCase()
) {
    fun correoCuenta(): String? = authRepository.currentUserEmail

    suspend operator fun invoke(nombre: String, telefono: String): AppResult<AuthSession> {
        val userId = authRepository.currentUserId.value ?: return AppResult.Failure(AppError.SessionExpired)
        val correo = authRepository.currentUserEmail?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.Validation(MENSAJE_SIN_CORREO))
        validarPerfil(nombre, telefono).primerMensaje()?.let { return AppResult.Failure(AppError.Validation(it)) }

        val usuario = Usuario(
            id = userId,
            nombre = nombre.trim(),
            correo = correo,
            telefono = telefono.trim(),
            rol = RolUsuario.CLIENTE,
            activo = true
        )
        return when (val creado = userRepository.createClientProfile(usuario)) {
            is AppResult.Failure -> creado
            is AppResult.Success -> when (val perfil = userRepository.getUser(userId)) {
                is AppResult.Failure -> perfil
                is AppResult.Success -> perfil.data.toAuthSession()
            }
        }
    }

    companion object {
        const val MENSAJE_SIN_CORREO = "No se pudo obtener el correo de la cuenta. Inicia sesión nuevamente."
    }
}

/** M7: el cliente edita su nombre y telefono (las reglas solo permiten nombre, correo y telefono). */
class ActualizarPerfilUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val validarPerfil: ValidarPerfilUseCase = ValidarPerfilUseCase()
) {
    suspend operator fun invoke(nombre: String, telefono: String): AppResult<PerfilActualizado> {
        val userId = authRepository.currentUserId.value ?: return AppResult.Failure(AppError.SessionExpired)
        validarPerfil(nombre, telefono).primerMensaje()?.let { return AppResult.Failure(AppError.Validation(it)) }
        val perfil = PerfilActualizado(nombre = nombre.trim(), telefono = telefono.trim())
        return when (val result = userRepository.actualizarPerfil(userId, perfil.nombre, perfil.telefono)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(perfil)
        }
    }
}

data class PerfilActualizado(val nombre: String, val telefono: String)
