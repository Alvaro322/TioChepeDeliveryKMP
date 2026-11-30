package com.tiochepe.delivery.presentation.repartidor

import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.EstadoBandejaPedidos
import com.tiochepe.delivery.presentation.common.PedidoUi

data class RepartidorScreenState(
    override val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
    override val isBusy: Boolean = false,
    /**
     * M11B: pedidos en_camino asignados a este repartidor. Mientras no este vacio la app comparte
     * su ubicacion (servicio en primer plano); vacio = deja de compartir.
     */
    val pedidosEnSeguimiento: Set<String> = emptySet()
) : EstadoBandejaPedidos

sealed interface RepartidorScreenEvent {
    data object Load : RepartidorScreenEvent
    data object Retry : RepartidorScreenEvent
    data class MarcarEnCamino(val orderId: String) : RepartidorScreenEvent
    data class MarcarEntregado(val orderId: String) : RepartidorScreenEvent
}

sealed interface RepartidorScreenEffect {
    data class ShowMessage(val message: String) : RepartidorScreenEffect
}
