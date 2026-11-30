package com.tiochepe.delivery.presentation.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.tiochepe.delivery.domain.model.UbicacionEntrega

/** M11A: resultado de pedir la posicion actual del telefono. */
sealed interface ResultadoUbicacion {
    data class Obtenida(val ubicacion: UbicacionEntrega) : ResultadoUbicacion
    /** El usuario nego el permiso de ubicacion: el pedido sigue solo con la direccion escrita. */
    data object PermisoDenegado : ResultadoUbicacion
    /** GPS apagado, sin senal o plataforma sin soporte. */
    data object NoDisponible : ResultadoUbicacion
}

/**
 * M11A: ubicacion del telefono y apertura de la app de mapas.
 * Android: permiso ACCESS_FINE_LOCATION en tiempo de ejecucion + FusedLocationProviderClient.
 * iOS: aun sin implementar ([disponible] = false).
 */
interface ProveedorUbicacion {
    val disponible: Boolean

    /** Pide el permiso si hace falta y entrega la posicion actual (una sola lectura). */
    fun solicitarUbicacionActual(alTerminar: (ResultadoUbicacion) -> Unit)

    /** Abre [enlace] con la app de mapas del telefono. false si no se pudo. */
    fun abrirEnlaceMapas(enlace: String): Boolean
}

@Composable
expect fun rememberProveedorUbicacion(): ProveedorUbicacion

/**
 * M11A: mapa OpenStreetMap (osmdroid en Android) con atribucion "© OpenStreetMap contributors".
 * [destino] es el pin del cliente; si [onMoverPin] no es null el pin se puede mover tocando
 * o arrastrando. [miPosicion] dibuja un segundo pin (posicion del repartidor) con el titulo
 * [tituloMiPosicion]. M11B: sin [destino] el mapa se centra en [miPosicion].
 * En iOS muestra un aviso.
 */
@Composable
expect fun MapaEntrega(
    destino: UbicacionEntrega?,
    modifier: Modifier = Modifier,
    miPosicion: UbicacionEntrega? = null,
    onMoverPin: ((UbicacionEntrega) -> Unit)? = null,
    tituloMiPosicion: String = "Tu posición"
)

/** Centro inicial del mapa cuando el cliente aun no marco nada: Pampas, Tayacaja, Huancavelica (sede de la polleria). */
val CENTRO_MAPA_POR_DEFECTO = UbicacionEntrega(lat = -12.3988, lng = -74.8702)

/** Zoom inicial de osmdroid que muestra la ciudad de Pampas completa. */
const val ZOOM_MAPA_CIUDAD = 15.0
