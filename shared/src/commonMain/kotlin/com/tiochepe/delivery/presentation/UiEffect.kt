package com.tiochepe.delivery.presentation

sealed interface UiEffect {
    data class ShowMessage(val message: String) : UiEffect
    data class Navigate(val route: String) : UiEffect
    data object NavigateBack : UiEffect
}