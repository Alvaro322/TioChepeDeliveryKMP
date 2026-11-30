package com.tiochepe.delivery.presentation.common

import androidx.compose.runtime.Composable

/**
 * M11B: enciende o apaga el envio de la ubicacion del repartidor.
 * Android: pide ACCESS_FINE_LOCATION (y POST_NOTIFICATIONS en Android 13+) y arranca un servicio en
 * primer plano con la notificacion "Compartiendo ubicacion del reparto". Nunca pide ubicacion en segundo plano.
 * iOS: aun sin implementar (no hace nada).
 */
interface ControladorSeguimiento {
    /**
     * Comparte la ubicacion con los pedidos [pedidoIds]; un conjunto vacio deja de compartir.
     * [alAvisar] recibe un mensaje para el usuario (p. ej. permiso negado).
     */
    fun actualizar(pedidoIds: Set<String>, alAvisar: (String) -> Unit)
}

@Composable
expect fun rememberControladorSeguimiento(): ControladorSeguimiento

const val MENSAJE_SIN_PERMISO_SEGUIMIENTO =
    "Sin permiso de ubicación el cliente no puede ver tu posición durante el reparto."
