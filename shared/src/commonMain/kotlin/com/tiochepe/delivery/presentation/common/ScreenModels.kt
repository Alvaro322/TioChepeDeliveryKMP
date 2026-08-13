package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.EstadoPedido

data class ProductoUi(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val categoria: String,
    val precioCentimos: Long,
    val precioTexto: String,
    val disponible: Boolean
)

data class CarritoItemUi(
    val productId: String,
    val nombre: String,
    val cantidad: Int,
    val precioUnitarioCentimos: Long,
    val precioUnitarioTexto: String,
    val subtotalCentimos: Long,
    val subtotalTexto: String
)

data class PedidoUi(
    val id: String,
    val estado: EstadoPedido,
    val estadoTexto: String,
    val totalCentimos: Long,
    val totalTexto: String,
    val telefonoEntrega: String?,
    val direccionEntrega: String?,
    val referenciaEntrega: String?,
    val metodoPago: String?,
    val observacionCliente: String?,
    val repartidorNombre: String?,
    val productos: List<String>,
    val seguimientoTexto: String,
    val ultimoCambioTexto: String?,
    val historialTextos: List<String>
)

data class EstadoCantidadUi(
    val estado: EstadoPedido,
    val etiqueta: String,
    val cantidad: Int
)

data class AdministradorResumenUi(
    val totalPedidos: Int,
    val ventasEntregadasTexto: String,
    val cantidades: List<EstadoCantidadUi>,
    val productosDisponibles: List<ProductoUi>,
    val ultimosCambios: List<String>,
    val ultimosPedidos: List<PedidoUi>
)
