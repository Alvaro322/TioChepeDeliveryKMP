package com.tiochepe.delivery.domain.model

fun rolUsuarioFromVisual(value: String?): RolUsuario? = when (value?.trim()?.lowercase()) {
    "cliente" -> RolUsuario.CLIENTE
    "recepcion", "recepción" -> RolUsuario.RECEPCION
    "cocina" -> RolUsuario.COCINA
    "repartidor" -> RolUsuario.REPARTIDOR
    "admin", "administrador" -> RolUsuario.ADMIN
    else -> null
}