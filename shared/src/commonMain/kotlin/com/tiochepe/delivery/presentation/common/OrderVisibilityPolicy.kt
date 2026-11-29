package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario

/**
 * M5: telefono, direccion y referencia segun rol y estado (mismo criterio que privado/entrega
 * en firestore.rules). Que el pedido sea del cliente o este asignado al repartidor lo garantizan
 * el repositorio y las reglas; aqui se oculta tambien lo que llegue de pedidos antiguos.
 */
fun RolUsuario.canViewDeliveryData(estado: EstadoPedido): Boolean = when (this) {
    RolUsuario.CLIENTE,
    RolUsuario.ADMIN -> true
    RolUsuario.RECEPCION -> estado == EstadoPedido.RECIBIDO
    RolUsuario.REPARTIDOR -> estado == EstadoPedido.EN_CAMINO
    RolUsuario.COCINA -> false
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
    showDeliveryData = role.canViewDeliveryData(estado),
    showPaymentMethod = role.canViewPaymentMethod(),
    showCustomerObservation = role.canViewCustomerObservation()
)
