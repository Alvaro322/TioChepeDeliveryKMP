package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.UbicacionEntrega
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * M11A: enlace "Como llegar" para el repartidor. Es un enlace universal de mapas (no usa
 * ninguna API de pago): el telefono lo abre con la app de mapas que tenga instalada.
 * Las coordenadas van siempre con punto decimal y 6 decimales (~10 cm), sin importar el idioma.
 */
class GenerarEnlaceRutaUseCase(
    private val validarUbicacion: ValidarUbicacionUseCase = ValidarUbicacionUseCase()
) {
    /** null si la ubicacion no es valida. */
    operator fun invoke(destino: UbicacionEntrega): String? {
        if (!validarUbicacion.esValida(destino)) return null
        return "$BASE_URL${formatearCoordenada(destino.lat)},${formatearCoordenada(destino.lng)}"
    }

    companion object {
        const val BASE_URL = "https://www.google.com/maps/dir/?api=1&destination="

        fun formatearCoordenada(valor: Double): String {
            val micro = (valor * 1_000_000.0).roundToLong()
            val signo = if (micro < 0) "-" else ""
            val absoluto = abs(micro)
            val entero = absoluto / 1_000_000
            val decimales = (absoluto % 1_000_000).toString().padStart(6, '0')
            return "$signo$entero.$decimales"
        }
    }
}
