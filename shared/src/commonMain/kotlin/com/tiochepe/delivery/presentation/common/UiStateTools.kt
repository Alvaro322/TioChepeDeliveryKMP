package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.presentation.UiState

fun <T> List<T>.toListUiState(): UiState<List<T>> = if (isEmpty()) UiState.Empty else UiState.Success(this)

fun AppError.canRetryRead(): Boolean = when (this) {
    AppError.NoConnection,
    AppError.Timeout,
    AppError.ServerError -> true
    else -> false
}