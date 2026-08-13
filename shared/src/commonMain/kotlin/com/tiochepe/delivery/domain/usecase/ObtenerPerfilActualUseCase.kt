package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.UserRepository

class ObtenerPerfilActualUseCase(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(): AppResult<AuthSession> {
        val userId = authRepository.currentUserId.value ?: return AppResult.Failure(AppError.SessionExpired)
        return when (val profile = userRepository.getUser(userId)) {
            is AppResult.Failure -> profile
            is AppResult.Success -> profile.data.toAuthSession()
        }
    }
}