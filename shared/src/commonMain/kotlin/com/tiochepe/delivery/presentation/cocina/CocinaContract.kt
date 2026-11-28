package com.tiochepe.delivery.presentation.cocina

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi

data class CocinaScreenState(
    val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
    val isBusy: Boolean = false
)

sealed interface CocinaScreenEvent {
    data object Load : CocinaScreenEvent
    data object Retry : CocinaScreenEvent
    data class MarcarEnPreparacion(val orderId: String) : CocinaScreenEvent
    data class MarcarListoEntrega(val orderId: String) : CocinaScreenEvent
}

sealed interface CocinaScreenEffect {
    data class ShowMessage(val message: String) : CocinaScreenEffect
}