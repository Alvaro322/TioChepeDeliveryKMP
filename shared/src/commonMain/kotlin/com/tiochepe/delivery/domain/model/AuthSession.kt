package com.tiochepe.delivery.domain.model

data class AuthSession(
    val userId: String,
    val nombre: String,
    val correo: String,
    val telefono: String?,
    val rol: RolUsuario
)