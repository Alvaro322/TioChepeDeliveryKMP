package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.repository.AuthRepository

class RestaurarSesionUseCase(
    private val authRepository: AuthRepository,
    private val obtenerPerfilActual: ObtenerPerfilActualUseCase
) {
    suspend operator fun invoke(): AppResult<AuthSession> {
        return when (val profile = obtenerPerfilActual()) {
            is AppResult.Success -> profile
            is AppResult.Failure -> {
                // M7: MissingProfile deja la sesion abierta para completar el perfil.
                if (profile.error != AppError.SessionExpired && profile.error != AppError.MissingProfile) {
                    authRepository.signOut()
                }
                profile
            }
        }
    }
}