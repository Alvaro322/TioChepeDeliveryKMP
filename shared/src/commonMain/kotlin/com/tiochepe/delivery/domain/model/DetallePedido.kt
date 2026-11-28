package com.tiochepe.delivery.domain.model

data class DetallePedido(
    val productoId: String,
    val nombreProducto: String,
    val cantidad: Int,
    val precioUnitarioCentimos: Long
)
