package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    suspend fun getUser(userId: String): AppResult<Usuario>

    suspend fun createClientProfile(user: Usuario): AppResult<Unit> {
        return AppResult.Failure(AppError.PermissionDenied)
    }

    fun observeUsersByRole(role: RolUsuario): Flow<AppResult<List<Usuario>>>

    suspend fun updateUserStatus(userId: String, active: Boolean): AppResult<Unit>
}