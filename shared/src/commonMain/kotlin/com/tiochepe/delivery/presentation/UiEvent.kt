package com.tiochepe.delivery.presentation

sealed interface UiEvent {
    data object Load : UiEvent
    data object Retry : UiEvent
    data object Refresh : UiEvent
}