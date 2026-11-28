package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.AdministradorResumenUi

data class AdministradorScreenState(
    val summaryState: UiState<AdministradorResumenUi> = UiState.Idle,
    val isBusy: Boolean = false
)

sealed interface AdministradorScreenEvent {
    data object Load : AdministradorScreenEvent
    data object Retry : AdministradorScreenEvent
}

sealed interface AdministradorScreenEffect {
    data class ShowMessage(val message: String) : AdministradorScreenEffect
}