package com.tiochepe.delivery.domain.model

object MetodoPagoPedido {
    const val EFECTIVO = "efectivo"
    const val YAPE = "yape"
    const val PLIN = "plin"

    val opciones: List<String> = listOf(EFECTIVO, YAPE, PLIN)

    fun normalizar(value: String): String = value.trim().lowercase()

    fun esValido(value: String): Boolean = normalizar(value) in opciones

    fun etiqueta(value: String): String = when (normalizar(value)) {
        EFECTIVO -> "Efectivo"
        YAPE -> "Yape"
        PLIN -> "Plin"
        else -> "No registrado"
    }
}
