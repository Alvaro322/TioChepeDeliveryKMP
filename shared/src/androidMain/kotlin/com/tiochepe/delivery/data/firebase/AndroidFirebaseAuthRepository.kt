package com.tiochepe.delivery.data.firebase

import com.google.firebase.auth.FirebaseAuth
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AndroidFirebaseAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : AuthRepository {
    private val userId = MutableStateFlow(auth.currentUser?.uid)
    override val currentUserId: StateFlow<String?> = userId
    override val currentUserEmail: String?
        get() = auth.currentUser?.email

    init {
        auth.addAuthStateListener { firebaseAuth ->
            userId.value = firebaseAuth.currentUser?.uid
        }
    }

    override suspend fun signIn(email: String, password: String): AppResult<String> = try {
        val result = auth.signInWithEmailAndPassword(email, password).awaitTask()
        val uid = result.user?.uid ?: return AppResult.Failure(AppError.SessionExpired)
        userId.value = uid
        AppResult.Success(uid)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun registerClient(email: String, password: String): AppResult<String> = try {
        val result = auth.createUserWithEmailAndPassword(email, password).awaitTask()
        val uid = result.user?.uid ?: return AppResult.Failure(AppError.SessionExpired)
        userId.value = uid
        AppResult.Success(uid)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun sendPasswordResetEmail(email: String): AppResult<Unit> = try {
        auth.sendPasswordResetEmail(email).awaitTask()
        AppResult.Success(Unit)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun signOut(): AppResult<Unit> = try {
        auth.signOut()
        userId.value = null
        AppResult.Success(Unit)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }
}
