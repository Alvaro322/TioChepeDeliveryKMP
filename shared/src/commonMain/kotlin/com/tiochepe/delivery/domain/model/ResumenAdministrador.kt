package com.tiochepe.delivery.domain.model

data class ResumenAdministrador(
    val totalPedidos: Int,
    val cantidadPorEstado: Map<EstadoPedido, Int>,
    val ventasEntregadasCentimos: Long,
    val productosDisponibles: List<Producto>,
    val ultimosCambios: List<HistorialEstadoPedido> = emptyList(),
    val ultimosPedidos: List<Pedido> = emptyList()
)
