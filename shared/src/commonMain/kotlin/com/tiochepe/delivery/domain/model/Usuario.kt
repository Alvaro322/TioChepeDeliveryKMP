package com.tiochepe.delivery.domain.model

data class Usuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val telefono: String? = null,
    val rol: RolUsuario,
    val activo: Boolean
)
