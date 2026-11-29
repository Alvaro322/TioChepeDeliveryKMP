package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.DetallePedido

data class ResumenItems(
    val texto: String,
    val cantidad: Int
)

/**
 * Arma el resumen que se guarda en el documento del pedido ("2x Pollo 1/4, 1x Gaseosa").
 * Asi las listas muestran los productos sin leer la subcoleccion items.
 * El texto se recorta a [MAX_LONGITUD] caracteres (firestore.rules valida el mismo limite).
 */
class GenerarResumenItemsUseCase {
    operator fun invoke(detalles: List<DetallePedido>): ResumenItems {
        val texto = detalles
            .filter { it.cantidad > 0 }
            .joinToString(separator = ", ") { "${it.cantidad}x ${it.nombreProducto.trim()}" }
        val recortado = if (texto.length > MAX_LONGITUD) {
            texto.take(MAX_LONGITUD - SUFIJO.length).trimEnd() + SUFIJO
        } else {
            texto
        }
        return ResumenItems(texto = recortado, cantidad = detalles.sumOf { it.cantidad.coerceAtLeast(0) })
    }

    companion object {
        const val MAX_LONGITUD = 300
        private const val SUFIJO = "..."
    }
}
