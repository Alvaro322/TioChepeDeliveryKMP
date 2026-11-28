package com.tiochepe.delivery.domain.model

data class Producto(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val precioCentimos: Long,
    val categoria: String,
    val disponible: Boolean
)
