package com.tiochepe.delivery.presentation.recepcion

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.EstadoBandejaPedidos
import com.tiochepe.delivery.presentation.common.PedidoUi

data class RecepcionScreenState(
    override val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
    override val isBusy: Boolean = false
) : EstadoBandejaPedidos

sealed interface RecepcionScreenEvent {
    data object Load : RecepcionScreenEvent
    data object Retry : RecepcionScreenEvent
    data class Confirmar(val orderId: String) : RecepcionScreenEvent
    data class Cancelar(val orderId: String) : RecepcionScreenEvent
}

sealed interface RecepcionScreenEffect {
    data class ShowMessage(val message: String) : RecepcionScreenEffect
}