package com.tiochepe.delivery.presentation.common

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

private val PERMISOS_UBICACION = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@Composable
actual fun rememberProveedorUbicacion(): ProveedorUbicacion {
    val context = LocalContext.current
    val proveedor = remember(context) { AndroidProveedorUbicacion(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permisos ->
        // Si el usuario elige "aproximada" (solo COARSE) tambien se acepta.
        proveedor.alResponderPermiso(concedido = permisos.values.any { it })
    }
    SideEffect { proveedor.pedirPermiso = { launcher.launch(PERMISOS_UBICACION) } }
    return proveedor
}

/** Una sola lectura con FusedLocationProviderClient; nada corre en segundo plano. */
private class AndroidProveedorUbicacion(private val context: Context) : ProveedorUbicacion {
    var pedirPermiso: (() -> Unit)? = null
    private var pendiente: ((ResultadoUbicacion) -> Unit)? = null

    override val disponible: Boolean = true

    override fun solicitarUbicacionActual(alTerminar: (ResultadoUbicacion) -> Unit) {
        if (tienePermiso()) {
            leerPosicion(alTerminar)
            return
        }
        val pedir = pedirPermiso ?: return alTerminar(ResultadoUbicacion.NoDisponible)
        pendiente = alTerminar
        pedir()
    }

    fun alResponderPermiso(concedido: Boolean) {
        val alTerminar = pendiente ?: return
        pendiente = null
        if (concedido) leerPosicion(alTerminar) else alTerminar(ResultadoUbicacion.PermisoDenegado)
    }

    override fun abrirEnlaceMapas(enlace: String): Boolean = try {
        // Excepcion aprobada en AGENTS.md: Intent solo en androidMain para "Como llegar".
        val abrir = Intent(Intent.ACTION_VIEW, Uri.parse(enlace)).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(abrir)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }

    private fun tienePermiso(): Boolean = PERMISOS_UBICACION.any { permiso ->
        ContextCompat.checkSelfPermission(context, permiso) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private fun leerPosicion(alTerminar: (ResultadoUbicacion) -> Unit) {
        try {
            val cliente = LocationServices.getFusedLocationProviderClient(context)
            cliente.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
                .addOnSuccessListener { posicion ->
                    if (posicion != null) {
                        alTerminar(ResultadoUbicacion.Obtenida(UbicacionEntrega(posicion.latitude, posicion.longitude)))
                    } else {
                        // GPS recien encendido: se intenta con la ultima posicion conocida.
                        cliente.lastLocation
                            .addOnSuccessListener { ultima ->
                                alTerminar(
                                    if (ultima != null) {
                                        ResultadoUbicacion.Obtenida(UbicacionEntrega(ultima.latitude, ultima.longitude))
                                    } else {
                                        ResultadoUbicacion.NoDisponible
                                    }
                                )
                            }
                            .addOnFailureListener { alTerminar(ResultadoUbicacion.NoDisponible) }
                    }
                }
                .addOnFailureListener { alTerminar(ResultadoUbicacion.NoDisponible) }
        } catch (_: SecurityException) {
            alTerminar(ResultadoUbicacion.PermisoDenegado)
        }
    }
}

/** Referencias que el mapa reutiliza entre recomposiciones. */
private class EstadoMapaOsm {
    var pinCliente: Marker? = null
    var pinPropio: Marker? = null
    var ultimoCentro: UbicacionEntrega? = null
    var editable: Boolean = false
}

@Composable
actual fun MapaEntrega(
    destino: UbicacionEntrega?,
    modifier: Modifier,
    miPosicion: UbicacionEntrega?,
    onMoverPin: ((UbicacionEntrega) -> Unit)?,
    tituloMiPosicion: String
) {
    val estado = remember { EstadoMapaOsm() }
    val moverPin by rememberUpdatedState(onMoverPin)
    val editable = onMoverPin != null

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.matchParentSize(),
            factory = { context ->
                configurarOsmdroid(context)
                crearMapa(context, estado) { punto -> moverPin?.invoke(punto) }
            },
            update = { mapa ->
                actualizarMapa(mapa, estado, destino, miPosicion, tituloMiPosicion, editable) { punto -> moverPin?.invoke(punto) }
            },
            onRelease = { mapa -> mapa.onDetach() }
        )
        // Atribucion obligatoria de los mosaicos de OpenStreetMap.
        Text(
            text = "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = Color.Black,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background(Color.White.copy(alpha = 0.8f))
                .padding(horizontal = 4.dp, vertical = 2.dp)
        )
    }
}

/**
 * La politica de uso de tile.openstreetmap.org exige un user agent propio de la app.
 * La cache de mosaicos va en cacheDir (no necesita permisos de almacenamiento).
 */
private fun configurarOsmdroid(context: Context) {
    val configuracion = Configuration.getInstance()
    configuracion.load(context, context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
    configuracion.userAgentValue = "${context.packageName}/TioChepeDelivery"
    val base = File(context.cacheDir, "osmdroid")
    configuracion.osmdroidBasePath = base
    configuracion.osmdroidTileCache = File(base, "tiles")
}

@SuppressLint("ClickableViewAccessibility")
private fun crearMapa(context: Context, estado: EstadoMapaOsm, alTocar: (UbicacionEntrega) -> Unit): MapView =
    MapView(context).apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        zoomController.setVisibility(CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT)
        controller.setZoom(ZOOM_MAPA_CIUDAD)
        controller.setCenter(GeoPoint(CENTRO_MAPA_POR_DEFECTO.lat, CENTRO_MAPA_POR_DEFECTO.lng))
        // Dentro de una columna con scroll: el gesto sobre el mapa no debe desplazar la pantalla.
        setOnTouchListener { vista, evento ->
            if (evento.action == MotionEvent.ACTION_DOWN) vista.parent?.requestDisallowInterceptTouchEvent(true)
            false
        }
        overlays.add(
            MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    if (!estado.editable) return false
                    alTocar(UbicacionEntrega(p.latitude, p.longitude))
                    return true
                }

                override fun longPressHelper(p: GeoPoint): Boolean = false
            })
        )
        onResume()
    }

private fun actualizarMapa(
    mapa: MapView,
    estado: EstadoMapaOsm,
    destino: UbicacionEntrega?,
    miPosicion: UbicacionEntrega?,
    tituloMiPosicion: String,
    editable: Boolean,
    alMover: (UbicacionEntrega) -> Unit
) {
    val pinCliente = estado.pinCliente ?: Marker(mapa).also { marcador ->
        marcador.title = "Punto de entrega"
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marcador.setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
            override fun onMarkerDrag(marker: Marker) = Unit
            override fun onMarkerDragStart(marker: Marker) = Unit
            override fun onMarkerDragEnd(marker: Marker) {
                alMover(UbicacionEntrega(marker.position.latitude, marker.position.longitude))
            }
        })
        estado.pinCliente = marcador
    }
    // Sin destino el pin no se dibuja; en modo editable el primer toque lo crea.
    estado.editable = editable
    pinCliente.isDraggable = editable
    if (destino != null) {
        pinCliente.position = GeoPoint(destino.lat, destino.lng)
        if (!mapa.overlays.contains(pinCliente)) mapa.overlays.add(pinCliente)
    } else {
        mapa.overlays.remove(pinCliente)
    }

    val pinPropio = estado.pinPropio ?: Marker(mapa).also { marcador ->
        marcador.title = tituloMiPosicion
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marcador.icon = marcador.icon?.mutate()?.also { icono -> icono.setTint(0xFF1565C0.toInt()) }
        estado.pinPropio = marcador
    }
    pinPropio.title = tituloMiPosicion
    if (miPosicion != null) {
        pinPropio.position = GeoPoint(miPosicion.lat, miPosicion.lng)
        if (!mapa.overlays.contains(pinPropio)) mapa.overlays.add(pinPropio)
    } else {
        mapa.overlays.remove(pinPropio)
    }

    // M11B: sin punto de entrega se sigue al segundo pin (repartidor).
    val centro = destino ?: miPosicion
    if (centro != null && centro != estado.ultimoCentro) {
        estado.ultimoCentro = centro
        mapa.controller.animateTo(GeoPoint(centro.lat, centro.lng))
    }
    mapa.invalidate()
}
