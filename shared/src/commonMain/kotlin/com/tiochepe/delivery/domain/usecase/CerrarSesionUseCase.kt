package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.AuthRepository

class CerrarSesionUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(): AppResult<Unit> = authRepository.signOut()
}