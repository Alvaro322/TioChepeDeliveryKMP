package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeAuthRepository(
    initialUserId: String? = null,
    private val credentials: Map<Pair<String, String>, String> = defaultCredentials,
    private val operationDelayMillis: Long = 250L,
    private var signInFailure: AppError? = null,
    private var signOutFailure: AppError? = null,
    private var registerFailure: AppError? = null,
    private var passwordResetFailure: AppError? = null
) : AuthRepository {
    private val userId = MutableStateFlow(initialUserId)
    private val registeredEmails = credentials.keys.map { it.first }.toMutableSet()
    override val currentUserId: StateFlow<String?> = userId
    private val emailsPorUsuario = credentials.entries.associate { (clave, uid) -> uid to clave.first }.toMutableMap()
    override val currentUserEmail: String?
        get() = userId.value?.let { emailsPorUsuario[it] }

    var signInCallCount: Int = 0
        private set
    var signOutCallCount: Int = 0
        private set
    var registerClientCallCount: Int = 0
        private set
    var passwordResetCallCount: Int = 0
        private set

    override suspend fun signIn(email: String, password: String): AppResult<String> {
        signInCallCount++
        delay(operationDelayMillis)
        signInFailure?.let { return AppResult.Failure(it) }
        val foundUserId = credentials[email.trim().lowercase() to password]
            ?: return AppResult.Failure(AppError.InvalidCredentials)
        userId.value = foundUserId
        return AppResult.Success(foundUserId)
    }

    override suspend fun registerClient(email: String, password: String): AppResult<String> {
        registerClientCallCount++
        delay(operationDelayMillis)
        registerFailure?.let { return AppResult.Failure(it) }
        val normalizedEmail = email.trim().lowercase()
        if (!registeredEmails.add(normalizedEmail)) {
            return AppResult.Failure(AppError.Validation("El correo ya está registrado."))
        }
        val generatedUserId = "cliente-${normalizedEmail.substringBefore('@').filter { it.isLetterOrDigit() }.ifBlank { "nuevo" }}"
        emailsPorUsuario[generatedUserId] = normalizedEmail
        userId.value = generatedUserId
        return AppResult.Success(generatedUserId)
    }

    override suspend fun signOut(): AppResult<Unit> {
        signOutCallCount++
        delay(operationDelayMillis)
        signOutFailure?.let { return AppResult.Failure(it) }
        userId.value = null
        return AppResult.Success(Unit)
    }

    override suspend fun sendPasswordResetEmail(email: String): AppResult<Unit> {
        passwordResetCallCount++
        delay(operationDelayMillis)
        passwordResetFailure?.let { return AppResult.Failure(it) }
        return AppResult.Success(Unit)
    }

    fun setCurrentUserId(value: String?) {
        userId.value = value
    }

    fun setSignInFailure(error: AppError?) {
        signInFailure = error
    }

    fun setSignOutFailure(error: AppError?) {
        signOutFailure = error
    }

    fun setRegisterFailure(error: AppError?) {
        registerFailure = error
    }

    fun setPasswordResetFailure(error: AppError?) {
        passwordResetFailure = error
    }

    private companion object {
        val defaultCredentials = mapOf(
            ("cliente@demo.local" to "123456") to "cliente-demo",
            ("admin@demo.local" to "123456") to "admin-demo",
            // M7: cuenta Auth sin documento en usuarios (registro interrumpido).
            ("incompleto@demo.local" to "123456") to "cliente-incompleto"
        )
    }
}
