package com.tiochepe.delivery.presentation.session

import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.presentation.app.DemoModule

object SessionRouter {
    fun moduleFor(role: RolUsuario): DemoModule = when (role) {
        RolUsuario.CLIENTE -> DemoModule.CLIENTE
        RolUsuario.RECEPCION -> DemoModule.RECEPCION
        RolUsuario.COCINA -> DemoModule.COCINA
        RolUsuario.REPARTIDOR -> DemoModule.REPARTIDOR
        RolUsuario.ADMIN -> DemoModule.ADMINISTRADOR
    }

    fun roleLabel(role: RolUsuario): String = when (role) {
        RolUsuario.CLIENTE -> "Cliente"
        RolUsuario.RECEPCION -> "Recepción"
        RolUsuario.COCINA -> "Cocina"
        RolUsuario.REPARTIDOR -> "Repartidor"
        RolUsuario.ADMIN -> "Administrador"
    }
}