package com.tiochepe.delivery.domain.model

data class Pedido(
    val id: String,
    val clienteId: String,
    val telefonoEntrega: String? = null,
    val direccionEntrega: String? = null,
    val referenciaEntrega: String? = null,
    val metodoPago: String,
    val observaciones: String,
    val observacionCliente: String = observaciones,
    val detalles: List<DetallePedido>,
    val totalCentimos: Long,
    val estado: EstadoPedido,
    val repartidorId: String? = null,
    val repartidorNombre: String? = null,
    val historial: List<HistorialEstadoPedido> = emptyList(),
    val solicitudId: String? = null,
    val ultimoCambio: HistorialEstadoPedido? = null,
    /** fechaCreacion de Firestore en milisegundos (UTC); null si aun no la asigna el servidor. */
    val fechaCreacionMillis: Long? = null
)
