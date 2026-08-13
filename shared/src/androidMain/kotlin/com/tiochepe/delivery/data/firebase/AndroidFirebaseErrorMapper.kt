package com.tiochepe.delivery.data.firebase

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.tiochepe.delivery.core.AppError

object AndroidFirebaseErrorMapper {
    fun map(throwable: Throwable): AppError = when (throwable) {
        is FirebaseAuthUserCollisionException -> AppError.Validation("El correo ya est\u00E1 registrado.")
        is FirebaseAuthInvalidCredentialsException,
        is FirebaseAuthInvalidUserException -> AppError.InvalidCredentials
        is FirebaseNetworkException -> AppError.NoConnection
        is FirebaseFirestoreException -> mapFirestore(throwable)
        else -> AppError.ServerError
    }

    private fun mapFirestore(error: FirebaseFirestoreException): AppError = when (error.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> AppError.PermissionDenied
        FirebaseFirestoreException.Code.UNAVAILABLE -> AppError.NoConnection
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> AppError.Timeout
        FirebaseFirestoreException.Code.NOT_FOUND -> AppError.MissingProfile
        else -> AppError.ServerError
    }
}
