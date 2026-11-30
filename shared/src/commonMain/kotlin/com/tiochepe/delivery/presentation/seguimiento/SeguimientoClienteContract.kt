package com.tiochepe.delivery.presentation.seguimiento

import com.tiochepe.delivery.domain.model.UbicacionEntrega

/** M11B: mapa "Ver en el mapa" del cliente con el pedido en camino. */
data class SeguimientoClienteState(
    /** Pedido abierto; null = dialogo cerrado. */
    val pedidoId: String? = null,
    val cargando: Boolean = false,
    /** Pin del cliente (privado/entrega); null si no marco punto al pedir. */
    val destino: UbicacionEntrega? = null,
    /** Pin del repartidor; null si no hay ubicacion reciente. */
    val repartidor: UbicacionEntrega? = null,
    val distanciaTexto: String? = null,
    val actualizadoTexto: String? = null,
    /** "Ubicacion no disponible por el momento" u otro aviso. */
    val aviso: String? = null
)

sealed interface SeguimientoClienteEvent {
    data class Abrir(val pedidoId: String) : SeguimientoClienteEvent
    data object Cerrar : SeguimientoClienteEvent
}

const val MENSAJE_UBICACION_NO_DISPONIBLE = "Ubicación no disponible por el momento"
const val MENSAJE_REPARTO_FINALIZADO = "El repartidor terminó el reparto."
