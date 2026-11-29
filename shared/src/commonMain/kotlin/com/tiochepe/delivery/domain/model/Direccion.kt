package com.tiochepe.delivery.domain.model

/** M7: direccion guardada del cliente en usuarios/{uid}/direcciones/{id}. */
data class Direccion(
    val id: String,
    val alias: String,
    val direccion: String,
    val referencia: String = ""
)

/** Errores por campo del formulario de perfil (null = campo valido). */
data class ErroresPerfil(
    val nombre: String? = null,
    val telefono: String? = null
) {
    val esValido: Boolean get() = nombre == null && telefono == null

    fun primerMensaje(): String? = nombre ?: telefono
}

/** Errores por campo del formulario de direccion (null = campo valido). */
data class ErroresDireccion(
    val alias: String? = null,
    val direccion: String? = null,
    val referencia: String? = null
) {
    val esValido: Boolean get() = alias == null && direccion == null && referencia == null

    fun primerMensaje(): String? = alias ?: direccion ?: referencia
}
