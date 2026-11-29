package com.tiochepe.delivery.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/** Pendiente para iOS (UIActivityViewController desde macOS). Por ahora informa que no esta disponible. */
@Composable
actual fun rememberCompartidorArchivos(): CompartidorArchivos = remember {
    object : CompartidorArchivos {
        override fun compartirCsv(nombreArchivo: String, contenido: String): Boolean = false
    }
}
