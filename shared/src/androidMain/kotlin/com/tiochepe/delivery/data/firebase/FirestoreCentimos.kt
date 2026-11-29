package com.tiochepe.delivery.data.firebase

/**
 * Normaliza precios leidos de Firestore. Los valores 1..99 se interpretan como soles
 * antiguos guardados sin convertir y se multiplican por 100; el resto ya son centimos.
 * Unica copia compartida por los repositorios de pedidos y productos.
 */
internal fun normalizeFirestoreCentimos(value: Long): Long {
    return if (value in 1L..99L) value * 100L else value
}
