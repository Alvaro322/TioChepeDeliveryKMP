package com.tiochepe.delivery.domain.model

/** Errores de validacion por campo del formulario de producto (null = campo valido). */
data class ErroresProducto(
    val nombre: String? = null,
    val precio: String? = null,
    val categoria: String? = null
) {
    val esValido: Boolean get() = nombre == null && precio == null && categoria == null

    fun primerMensaje(): String? = nombre ?: precio ?: categoria
}
