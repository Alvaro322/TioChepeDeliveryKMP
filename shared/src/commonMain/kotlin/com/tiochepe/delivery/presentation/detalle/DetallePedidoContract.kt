package com.tiochepe.delivery.presentation.detalle

import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi

data class DetallePedidoState(
    /** Pedido abierto; null = dialogo cerrado. */
    val pedidoId: String? = null,
    val detalleState: UiState<PedidoUi> = UiState.Idle
)

sealed interface DetallePedidoEvent {
    data class Abrir(val pedidoId: String, val rol: RolUsuario) : DetallePedidoEvent
    data object Reintentar : DetallePedidoEvent
    data object Cerrar : DetallePedidoEvent
}
