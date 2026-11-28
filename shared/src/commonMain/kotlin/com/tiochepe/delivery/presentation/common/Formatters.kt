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

private val SOLES_INPUT = Regex("""^\d{1,6}([.,]\d{1,2})?$""")

/**
 * Convierte el texto que escribe el admin en soles a centimos: "18.50" -> 1850, "18,5" -> 1850,
 * "18" -> 1800. Devuelve null si el texto no es un monto valido (vacio, negativo, mas de 2 decimales).
 */
fun String.solesACentimosOrNull(): Long? {
    val text = trim().removePrefix("S/").trim()
    if (!SOLES_INPUT.matches(text)) return null
    val parts = text.replace(',', '.').split('.')
    val soles = parts[0].toLong()
    val cents = parts.getOrNull(1)?.padEnd(2, '0')?.toLong() ?: 0L
    return soles * 100 + cents
}

/** Centimos al texto editable del formulario: 1850 -> "18.50". */
fun Long.asSolesInput(): String = "${this / 100}.${(this % 100).toString().padStart(2, '0')}"
