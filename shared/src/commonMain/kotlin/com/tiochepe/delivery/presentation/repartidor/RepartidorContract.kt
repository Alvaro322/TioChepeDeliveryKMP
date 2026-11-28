package com.tiochepe.delivery.presentation.repartidor

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi

data class RepartidorScreenState(
    val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
    val isBusy: Boolean = false
)

sealed interface RepartidorScreenEvent {
    data object Load : RepartidorScreenEvent
    data object Retry : RepartidorScreenEvent
    data class MarcarEnCamino(val orderId: String) : RepartidorScreenEvent
    data class MarcarEntregado(val orderId: String) : RepartidorScreenEvent
}

sealed interface RepartidorScreenEffect {
    data class ShowMessage(val message: String) : RepartidorScreenEffect
}