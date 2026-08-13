package com.tiochepe.delivery.domain.model

data class HistorialEstadoPedido(
    val estadoAnterior: EstadoPedido?,
    val estadoNuevo: EstadoPedido,
    val usuarioId: String,
    val usuarioNombre: String,
    val rolVisual: String,
    val observacion: String
)
