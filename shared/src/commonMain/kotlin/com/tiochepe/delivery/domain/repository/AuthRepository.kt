package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUserId: StateFlow<String?>

    suspend fun signIn(email: String, password: String): AppResult<String>

    suspend fun registerClient(email: String, password: String): AppResult<String> {
        return AppResult.Failure(AppError.Validation("El registro real se implementará en una fase posterior."))
    }

    suspend fun sendPasswordResetEmail(email: String): AppResult<Unit> {
        return AppResult.Failure(AppError.Validation("La recuperacion de contrasena se implementara en una fase posterior."))
    }

    suspend fun signOut(): AppResult<Unit>
}
