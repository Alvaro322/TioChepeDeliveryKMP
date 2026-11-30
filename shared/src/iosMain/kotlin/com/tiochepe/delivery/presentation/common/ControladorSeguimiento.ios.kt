package com.tiochepe.delivery.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** M11B: en iOS aun no se comparte la ubicacion del repartidor. */
@Composable
actual fun rememberControladorSeguimiento(): ControladorSeguimiento = remember {
    object : ControladorSeguimiento {
        override fun actualizar(pedidoIds: Set<String>, alAvisar: (String) -> Unit) = Unit
    }
}
