package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.Usuario
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.UserRepository

class IniciarSesionUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(email: String, password: String): AppResult<AuthSession> {
        return when (val signInResult = authRepository.signIn(email, password)) {
            is AppResult.Failure -> signInResult
            is AppResult.Success -> validateSignedInProfile(signInResult.data)
        }
    }

    private suspend fun validateSignedInProfile(userId: String): AppResult<AuthSession> {
        return when (val profile = userRepository.getUser(userId)) {
            // M7: sin documento en usuarios (registro interrumpido) la sesion sigue abierta
            // para que el usuario complete su perfil (CompletarPerfilUseCase) o cancele.
            is AppResult.Failure -> {
                if (profile.error != AppError.MissingProfile) authRepository.signOut()
                profile
            }
            is AppResult.Success -> when (val session = profile.data.toAuthSession()) {
                is AppResult.Failure -> {
                    authRepository.signOut()
                    session
                }
                is AppResult.Success -> session
            }
        }
    }
}

internal fun Usuario.toAuthSession(): AppResult<AuthSession> {
    if (!activo) return AppResult.Failure(AppError.InactiveUser)
    return AppResult.Success(
        AuthSession(
            userId = id,
            nombre = nombre,
            correo = correo,
            telefono = telefono,
            rol = rol
        )
    )
}