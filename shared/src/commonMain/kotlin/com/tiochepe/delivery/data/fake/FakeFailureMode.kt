package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError

enum class FakeFailureMode {
    NONE,
    NO_CONNECTION,
    TIMEOUT,
    PERMISSION_DENIED,
    SERVER_ERROR
}

fun FakeFailureMode.toAppError(): AppError? = when (this) {
    FakeFailureMode.NONE -> null
    FakeFailureMode.NO_CONNECTION -> AppError.NoConnection
    FakeFailureMode.TIMEOUT -> AppError.Timeout
    FakeFailureMode.PERMISSION_DENIED -> AppError.PermissionDenied
    FakeFailureMode.SERVER_ERROR -> AppError.ServerError
}