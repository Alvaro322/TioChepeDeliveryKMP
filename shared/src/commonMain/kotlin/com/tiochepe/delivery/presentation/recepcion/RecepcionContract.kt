package com.tiochepe.delivery.presentation.recepcion

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi

data class RecepcionScreenState(
    val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
    val isBusy: Boolean = false
)

sealed interface RecepcionScreenEvent {
    data object Load : RecepcionScreenEvent
    data object Retry : RecepcionScreenEvent
    data class Confirmar(val orderId: String) : RecepcionScreenEvent
    data class Cancelar(val orderId: String) : RecepcionScreenEvent
}

sealed interface RecepcionScreenEffect {
    data class ShowMessage(val message: String) : RecepcionScreenEffect
}