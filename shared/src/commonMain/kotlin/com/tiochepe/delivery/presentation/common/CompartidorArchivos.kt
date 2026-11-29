package com.tiochepe.delivery.presentation.common

import androidx.compose.runtime.Composable

/** Comparte un archivo con las apps del telefono (WhatsApp, correo, Drive...). */
interface CompartidorArchivos {
    /** Devuelve false si la plataforma no puede compartir o si fallo al preparar el archivo. */
    fun compartirCsv(nombreArchivo: String, contenido: String): Boolean
}

/** Android: FileProvider + Intent de compartir. iOS: aun sin implementar. */
@Composable
expect fun rememberCompartidorArchivos(): CompartidorArchivos
