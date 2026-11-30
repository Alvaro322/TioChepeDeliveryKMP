package com.tiochepe.delivery.presentation.detalle

import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi

data class DetallePedidoState(
    /** Pedido abierto; null = dialogo cerrado. */
    val pedidoId: String? = null,
    val detalleState: UiState<PedidoUi> = UiState.Idle,
    /** M11A: solo para el repartidor con el pedido en_camino y con punto marcado por el cliente. */
    val mapaRepartidor: MapaRepartidorUi? = null
)

/** Pin del cliente + enlace "Como llegar" (https://www.google.com/maps/dir/?api=1&destination=lat,lng). */
data class MapaRepartidorUi(
    val destino: UbicacionEntrega,
    val enlaceRuta: String
)

sealed interface DetallePedidoEvent {
    data class Abrir(val pedidoId: String, val rol: RolUsuario) : DetallePedidoEvent
    data object Reintentar : DetallePedidoEvent
    data object Cerrar : DetallePedidoEvent
}
