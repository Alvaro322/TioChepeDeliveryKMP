package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.AuthRepository

class EnviarRecuperacionContrasenaUseCase(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String): AppResult<Unit> {
        return authRepository.sendPasswordResetEmail(email.trim().lowercase())
    }
}
