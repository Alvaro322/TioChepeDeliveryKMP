package com.tiochepe.delivery.domain.model

data class Pedido(
    val id: String,
    val clienteId: String,
    val telefonoEntrega: String? = null,
    val direccionEntrega: String? = null,
    val referenciaEntrega: String? = null,
    /** M11A: viene de privado/entrega (lat/lng); solo la ven los roles que pueden leer la entrega. */
    val ubicacionEntrega: UbicacionEntrega? = null,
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
    val fechaCreacionMillis: Long? = null,
    /**
     * Texto guardado en el pedido al crearlo (ej. "2x Pollo 1/4, 1x Gaseosa") para mostrar la tarjeta
     * sin leer la subcoleccion items. Null en pedidos antiguos.
     */
    val resumenItems: String? = null,
    /** Suma de cantidades guardada al crear el pedido. Null en pedidos antiguos. */
    val cantidadItems: Int? = null
)

/**
 * Pagina de pedidos para el admin. [cursor] apunta al ultimo pedido de la pagina;
 * [hayMas] es true si la pagina vino llena y puede haber mas pedidos.
 */
data class PaginaPedidos(
    val pedidos: List<Pedido>,
    val cursor: CursorPedidos?,
    val hayMas: Boolean
)

/** Posicion para continuar la paginacion (fechaCreacion exacta de Firestore + id como desempate). */
data class CursorPedidos(
    val pedidoId: String,
    val fechaSegundos: Long,
    val fechaNanos: Int
)

/** Conteos calculados en el servidor (agregaciones), sin descargar los pedidos. */
data class ConteoPedidos(
    val totalPedidos: Int,
    val cantidadPorEstado: Map<EstadoPedido, Int>,
    val ventasEntregadasCentimos: Long
)
