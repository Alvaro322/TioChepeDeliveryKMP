package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.etiqueta

fun Long.asSoles(): String {
    val amount = if (this < 0) -this else this
    val sign = if (this < 0) "-" else ""
    val soles = amount / 100
    val cents = amount % 100
    return "S/ $sign$soles.${cents.toString().padStart(2, '0')}"
}

fun EstadoPedido.asLabel(): String = etiqueta()
