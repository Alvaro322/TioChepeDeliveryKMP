package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.UserRepository

class RegistrarClienteUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(
        nombre: String,
        correo: String,
        telefono: String,
        password: String
    ): AppResult<AuthSession> {
        val normalizedEmail = correo.trim().lowercase()
        return when (val authResult = authRepository.registerClient(normalizedEmail, password)) {
            is AppResult.Failure -> authResult
            is AppResult.Success -> createProfileAndSession(
                userId = authResult.data,
                nombre = nombre.trim(),
                correo = normalizedEmail,
                telefono = telefono.trim()
            )
        }
    }

    private suspend fun createProfileAndSession(
        userId: String,
        nombre: String,
        correo: String,
        telefono: String
    ): AppResult<AuthSession> {
        val user = Usuario(
            id = userId,
            nombre = nombre,
            correo = correo,
            telefono = telefono,
            rol = RolUsuario.CLIENTE,
            activo = true
        )

        return when (val createResult = userRepository.createClientProfile(user)) {
            is AppResult.Failure -> {
                authRepository.signOut()
                createResult
            }
            is AppResult.Success -> loadCreatedSession(userId)
        }
    }

    private suspend fun loadCreatedSession(userId: String): AppResult<AuthSession> {
        return when (val profile = userRepository.getUser(userId)) {
            is AppResult.Failure -> {
                authRepository.signOut()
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
