package com.tiochepe.delivery.presentation.common

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberCompartidorArchivos(): CompartidorArchivos {
    val context = LocalContext.current
    return remember(context) { AndroidCompartidorArchivos(context) }
}

/**
 * Guarda el CSV en cacheDir/reportes (declarado en res/xml/rutas_reportes.xml de androidApp)
 * y abre el selector de compartir. El permiso de lectura es temporal y solo para ese archivo.
 */
private class AndroidCompartidorArchivos(private val context: Context) : CompartidorArchivos {
    override fun compartirCsv(nombreArchivo: String, contenido: String): Boolean = try {
        val carpeta = File(context.cacheDir, CARPETA_REPORTES).apply { mkdirs() }
        // Limpia reportes anteriores para no acumular archivos en cache.
        carpeta.listFiles()?.forEach { it.delete() }
        val archivo = File(carpeta, nombreArchivo)
        // BOM UTF-8 para que Excel muestre bien las tildes.
        archivo.writeText(BOM_UTF8 + contenido, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(context, "${context.packageName}$SUFIJO_AUTORIDAD", archivo)
        val enviar = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, nombreArchivo)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val selector = Intent.createChooser(enviar, "Compartir reporte").apply {
            if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(selector)
        true
    } catch (_: Exception) {
        false
    }

    private companion object {
        const val CARPETA_REPORTES = "reportes"
        const val SUFIJO_AUTORIDAD = ".reportes"
        const val BOM_UTF8 = "﻿"
    }
}
