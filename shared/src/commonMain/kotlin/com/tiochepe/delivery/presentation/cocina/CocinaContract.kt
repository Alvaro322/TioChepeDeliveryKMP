package com.tiochepe.delivery.presentation.cocina

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.EstadoBandejaPedidos
import com.tiochepe.delivery.presentation.common.PedidoUi

data class CocinaScreenState(
    override val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
    override val isBusy: Boolean = false
) : EstadoBandejaPedidos

sealed interface CocinaScreenEvent {
    data object Load : CocinaScreenEvent
    data object Retry : CocinaScreenEvent
    data class MarcarEnPreparacion(val orderId: String) : CocinaScreenEvent
    data class MarcarListoEntrega(val orderId: String) : CocinaScreenEvent
}

sealed interface CocinaScreenEffect {
    data class ShowMessage(val message: String) : CocinaScreenEffect
}