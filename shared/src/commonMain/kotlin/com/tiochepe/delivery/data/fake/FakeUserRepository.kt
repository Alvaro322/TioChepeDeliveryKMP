package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario
import com.tiochepe.delivery.domain.repository.UserRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeUserRepository(
    initialUsers: List<Usuario> = FakeData.usuarios,
    private val operationDelayMillis: Long = 200L,
    private var readFailure: AppError? = null,
    private var createFailure: AppError? = null,
    private var updateFailure: AppError? = null
) : UserRepository {
    private val users = initialUsers.associateBy { it.id }.toMutableMap()
    private val userFailures = mutableMapOf<String, AppError>()

    override suspend fun getUser(userId: String): AppResult<Usuario> {
        delay(operationDelayMillis)
        readFailure?.let { return AppResult.Failure(it) }
        userFailures[userId]?.let { return AppResult.Failure(it) }
        return users[userId]
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(AppError.MissingProfile)
    }

    override suspend fun createClientProfile(user: Usuario): AppResult<Unit> {
        delay(operationDelayMillis)
        createFailure?.let { return AppResult.Failure(it) }
        users[user.id] = user.copy(rol = RolUsuario.CLIENTE, activo = true)
        return AppResult.Success(Unit)
    }

    override suspend fun actualizarPerfil(userId: String, nombre: String, telefono: String): AppResult<Unit> {
        delay(operationDelayMillis)
        updateFailure?.let { return AppResult.Failure(it) }
        val actual = users[userId] ?: return AppResult.Failure(AppError.MissingProfile)
        users[userId] = actual.copy(nombre = nombre.trim(), telefono = telefono.trim())
        return AppResult.Success(Unit)
    }

    override fun observeUsersByRole(role: RolUsuario): Flow<AppResult<List<Usuario>>> {
        val failure = readFailure
        return if (failure != null) {
            flowOf(AppResult.Failure(failure))
        } else {
            flowOf(AppResult.Success(users.values.filter { it.rol == role }))
        }
    }

    override suspend fun updateUserStatus(userId: String, active: Boolean): AppResult<Unit> {
        delay(operationDelayMillis)
        return AppResult.Failure(AppError.PermissionDenied)
    }

    fun setReadFailure(error: AppError?) {
        readFailure = error
    }

    fun setCreateFailure(error: AppError?) {
        createFailure = error
    }

    fun setUpdateFailure(error: AppError?) {
        updateFailure = error
    }

    fun setUserFailure(userId: String, error: AppError?) {
        if (error == null) userFailures.remove(userId) else userFailures[userId] = error
    }

    fun replaceUser(user: Usuario) {
        users[user.id] = user
        userFailures.remove(user.id)
    }

    fun removeUser(userId: String) {
        users.remove(userId)
    }

    fun currentUsers(): List<Usuario> = users.values.toList()
}