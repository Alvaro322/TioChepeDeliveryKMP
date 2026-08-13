package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.RolUsuario

fun inAppOrderAlerts(
    role: RolUsuario,
    previous: List<PedidoUi>,
    current: List<PedidoUi>,
    wasLoaded: Boolean
): List<String> {
    if (!wasLoaded) return emptyList()
    return when (role) {
        RolUsuario.CLIENTE -> clientOrderStatusAlerts(previous, current)
        RolUsuario.RECEPCION -> newOrderAlerts(previous, current, "Nuevo pedido recibido.")
        RolUsuario.COCINA -> newOrderAlerts(previous, current, "Nuevo pedido confirmado.")
        RolUsuario.REPARTIDOR -> newOrderAlerts(previous, current, "Pedido listo para entrega.")
        RolUsuario.ADMIN -> emptyList()
    }
}

private fun clientOrderStatusAlerts(previous: List<PedidoUi>, current: List<PedidoUi>): List<String> {
    val previousById = previous.associateBy { order -> order.id }
    return current.mapNotNull { order ->
        val old = previousById[order.id] ?: return@mapNotNull null
        if (old.estado != order.estado) {
            "Tu pedido cambio a: ${order.estadoTexto}."
        } else {
            null
        }
    }.distinct()
}

private fun newOrderAlerts(previous: List<PedidoUi>, current: List<PedidoUi>, message: String): List<String> {
    val previousIds = previous.map { order -> order.id }.toSet()
    return if (current.any { order -> order.id !in previousIds }) listOf(message) else emptyList()
}
