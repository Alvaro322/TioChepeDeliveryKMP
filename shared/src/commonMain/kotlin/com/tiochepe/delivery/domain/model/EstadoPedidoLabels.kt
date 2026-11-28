package com.tiochepe.delivery.domain.model

fun EstadoPedido.etiqueta(): String = when (this) {
    EstadoPedido.RECIBIDO -> "recibido"
    EstadoPedido.CONFIRMADO -> "confirmado"
    EstadoPedido.EN_PREPARACION -> "en preparación"
    EstadoPedido.LISTO_ENTREGA -> "listo para entrega"
    EstadoPedido.EN_CAMINO -> "en camino"
    EstadoPedido.ENTREGADO -> "entregado"
    EstadoPedido.CANCELADO -> "cancelado"
}