package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario

fun RolUsuario.canViewDeliveryData(): Boolean = when (this) {
    RolUsuario.CLIENTE,
    RolUsuario.RECEPCION,
    RolUsuario.REPARTIDOR -> true
    RolUsuario.COCINA,
    RolUsuario.ADMIN -> false
}

fun RolUsuario.canViewPaymentMethod(): Boolean = when (this) {
    RolUsuario.COCINA -> false
    RolUsuario.CLIENTE,
    RolUsuario.RECEPCION,
    RolUsuario.REPARTIDOR,
    RolUsuario.ADMIN -> true
}

fun RolUsuario.canViewCustomerObservation(): Boolean = true

fun Pedido.toUiForRole(role: RolUsuario): PedidoUi = toUi(
    showDeliveryData = role.canViewDeliveryData(),
    showPaymentMethod = role.canViewPaymentMethod(),
    showCustomerObservation = role.canViewCustomerObservation()
)
