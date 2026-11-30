package com.tiochepe.delivery.presentation.common

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.tiochepe.delivery.seguimiento.SeguimientoUbicacionService

@Composable
actual fun rememberControladorSeguimiento(): ControladorSeguimiento {
    val context = LocalContext.current
    val controlador = remember(context) { AndroidControladorSeguimiento(context.applicationContext) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permisos ->
        controlador.alResponderPermisos(
            ubicacionConcedida = permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permisos[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        )
    }
    SideEffect { controlador.pedirPermisos = { permisos -> launcher.launch(permisos) } }
    return controlador
}

/**
 * M11B: los permisos se piden con la app en pantalla (Android 14 exige que el servicio de ubicacion
 * en primer plano arranque asi). No se pide ACCESS_BACKGROUND_LOCATION.
 */
private class AndroidControladorSeguimiento(private val context: Context) : ControladorSeguimiento {
    var pedirPermisos: ((Array<String>) -> Unit)? = null
    private var pendientes: Set<String> = emptySet()
    private var avisoPendiente: ((String) -> Unit)? = null

    override fun actualizar(pedidoIds: Set<String>, alAvisar: (String) -> Unit) {
        if (pedidoIds.isEmpty()) {
            pendientes = emptySet()
            SeguimientoUbicacionService.detener(context)
            return
        }
        val faltantes = permisosFaltantes()
        if (tieneUbicacion() && faltantes.isEmpty()) {
            SeguimientoUbicacionService.compartir(context, pedidoIds)
            return
        }
        val pedir = pedirPermisos
        if (pedir == null) {
            // Sin launcher (no deberia pasar): se comparte si al menos hay permiso de ubicacion.
            if (tieneUbicacion()) SeguimientoUbicacionService.compartir(context, pedidoIds) else alAvisar(MENSAJE_SIN_PERMISO_SEGUIMIENTO)
            return
        }
        pendientes = pedidoIds
        avisoPendiente = alAvisar
        pedir(faltantes.toTypedArray())
    }

    fun alResponderPermisos(ubicacionConcedida: Boolean) {
        val pedidos = pendientes
        val avisar = avisoPendiente
        pendientes = emptySet()
        avisoPendiente = null
        if (pedidos.isEmpty()) return
        // Sin POST_NOTIFICATIONS el servicio igual corre; la notificacion queda en el administrador de tareas.
        if (ubicacionConcedida || tieneUbicacion()) {
            SeguimientoUbicacionService.compartir(context, pedidos)
        } else {
            avisar?.invoke(MENSAJE_SIN_PERMISO_SEGUIMIENTO)
        }
    }

    private fun concedido(permiso: String): Boolean =
        ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED

    private fun tieneUbicacion(): Boolean =
        concedido(Manifest.permission.ACCESS_FINE_LOCATION) || concedido(Manifest.permission.ACCESS_COARSE_LOCATION)

    private fun permisosFaltantes(): List<String> = buildList {
        if (!tieneUbicacion()) {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !concedido(Manifest.permission.POST_NOTIFICATIONS)) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
