package com.tiochepe.delivery.domain.model

/**
 * M11B: ultima posicion del repartidor para un pedido en camino (seguimiento/{pedidoId}).
 * Solo existe mientras el pedido esta en_camino; al entregarlo o cerrar sesion se marca [finalizado].
 */
data class SeguimientoPedido(
    val pedidoId: String,
    val ubicacion: UbicacionEntrega,
    /** Precision horizontal del GPS en metros. */
    val precisionMetros: Double,
    /** fechaActualizacion (serverTimestamp) en milisegundos; null si el servidor aun no la asigna. */
    val fechaActualizacionMillis: Long?,
    val finalizado: Boolean
)

/** M11B: lectura del GPS del repartidor antes de enviarla. [instanteMillis] sirve para medir intervalos. */
data class LecturaUbicacion(
    val ubicacion: UbicacionEntrega,
    val precisionMetros: Double,
    val instanteMillis: Long
)
