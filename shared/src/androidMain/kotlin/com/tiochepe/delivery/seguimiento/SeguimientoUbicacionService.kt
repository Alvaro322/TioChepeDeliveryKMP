package com.tiochepe.delivery.seguimiento

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.auth.FirebaseAuth
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.firebase.AndroidFirebaseDependencies
import com.tiochepe.delivery.domain.model.LecturaUbicacion
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.usecase.PublicarUbicacionRepartidorUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * M11B: servicio en primer plano (tipo location) que envia la posicion del repartidor a
 * seguimiento/{pedidoId} mientras sus pedidos estan en_camino. Muestra siempre la notificacion
 * "Compartiendo ubicacion del reparto". Solo arranca con la app en pantalla y con permiso de ubicacion
 * concedido; no pide ubicacion en segundo plano. Se detiene si no hay sesion o Firestore rechaza la escritura.
 * Excepcion aprobada en AGENTS.md: Intent solo en androidMain para iniciar/detener este servicio.
 */
class SeguimientoUbicacionService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val publicarUbicacion by lazy {
        PublicarUbicacionRepartidorUseCase(AndroidFirebaseDependencies.seguimientoRepository)
    }
    private var clienteUbicacion: FusedLocationProviderClient? = null
    private var callback: LocationCallback? = null
    private var pedidoIds: Set<String> = emptySet()
    private var ultimaEnviada: LecturaUbicacion? = null
    private var enviando = false
    private var escuchaSesion: FirebaseAuth.AuthStateListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val ids = intent?.getStringArrayExtra(EXTRA_PEDIDOS)?.toSet().orEmpty()
        if (ids.isEmpty() || !tienePermisoUbicacion() || !iniciarPrimerPlano()) {
            detener()
            return START_NOT_STICKY
        }
        // Un pedido nuevo recibe la posicion de inmediato.
        if (!pedidoIds.containsAll(ids)) ultimaEnviada = null
        pedidoIds = ids
        vigilarSesion()
        iniciarLecturas()
        // Si el sistema mata el servicio no se reinicia solo: lo vuelve a encender la app al abrirse.
        return START_NOT_STICKY
    }

    private fun iniciarPrimerPlano(): Boolean = try {
        crearCanal()
        val tipo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        ServiceCompat.startForeground(this, ID_NOTIFICACION, crearNotificacion(), tipo)
        true
    } catch (_: Exception) {
        // Android 12+ no permite iniciarlo desde segundo plano; Android 14 exige el permiso concedido.
        false
    }

    private fun crearCanal() {
        val canal = NotificationChannelCompat.Builder(CANAL, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName("Seguimiento del reparto")
            .setDescription("Aviso visible mientras se comparte la ubicación con el cliente.")
            .build()
        NotificationManagerCompat.from(this).createNotificationChannel(canal)
    }

    private fun crearNotificacion() = NotificationCompat.Builder(this, CANAL)
        .setSmallIcon(android.R.drawable.ic_menu_mylocation)
        .setContentTitle(TITULO_NOTIFICACION)
        .setContentText("El cliente ve tu posición hasta que marques el pedido como entregado.")
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentIntent(abrirApp())
        .build()

    private fun abrirApp(): PendingIntent? {
        val abrir = packageManager.getLaunchIntentForPackage(packageName) ?: return null
        return PendingIntent.getActivity(this, 0, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun vigilarSesion() {
        if (escuchaSesion != null) return
        val escucha = FirebaseAuth.AuthStateListener { auth -> if (auth.currentUser == null) detener() }
        escuchaSesion = escucha
        FirebaseAuth.getInstance().addAuthStateListener(escucha)
    }

    @SuppressLint("MissingPermission")
    private fun iniciarLecturas() {
        if (callback != null) return
        val cliente = LocationServices.getFusedLocationProviderClient(this)
        val solicitud = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, INTERVALO_GPS_MILLIS)
            .setMinUpdateIntervalMillis(PublicarUbicacionRepartidorUseCase.INTERVALO_MINIMO_MILLIS)
            .build()
        val nuevoCallback = object : LocationCallback() {
            override fun onLocationResult(resultado: LocationResult) {
                val posicion = resultado.lastLocation ?: return
                alRecibir(
                    LecturaUbicacion(
                        ubicacion = UbicacionEntrega(posicion.latitude, posicion.longitude),
                        precisionMetros = if (posicion.hasAccuracy()) posicion.accuracy.toDouble() else 0.0,
                        instanteMillis = SystemClock.elapsedRealtime()
                    )
                )
            }
        }
        try {
            cliente.requestLocationUpdates(solicitud, nuevoCallback, Looper.getMainLooper())
            clienteUbicacion = cliente
            callback = nuevoCallback
        } catch (_: SecurityException) {
            detener()
        }
    }

    private fun alRecibir(lectura: LecturaUbicacion) {
        // Sin conexion la escritura queda pendiente: no se apilan mas envios hasta que termine.
        if (enviando || pedidoIds.isEmpty() || !publicarUbicacion.debePublicar(ultimaEnviada, lectura)) return
        enviando = true
        val destinos = pedidoIds
        scope.launch {
            val resultado = publicarUbicacion(destinos, lectura)
            enviando = false
            when (resultado) {
                is AppResult.Success -> ultimaEnviada = lectura
                is AppResult.Failure -> if (resultado.error == AppError.PermissionDenied || resultado.error == AppError.SessionExpired) {
                    // El pedido ya no esta en_camino o ya no es de este repartidor.
                    detener()
                }
            }
        }
    }

    private fun tienePermisoUbicacion(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    private fun detenerLecturas() {
        callback?.let { clienteUbicacion?.removeLocationUpdates(it) }
        callback = null
        clienteUbicacion = null
    }

    private fun detener() {
        detenerLecturas()
        pedidoIds = emptySet()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        detenerLecturas()
        escuchaSesion?.let { FirebaseAuth.getInstance().removeAuthStateListener(it) }
        escuchaSesion = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val TITULO_NOTIFICACION = "Compartiendo ubicación del reparto"
        private const val CANAL = "seguimiento_reparto"
        private const val ID_NOTIFICACION = 1101
        private const val EXTRA_PEDIDOS = "pedidos"
        /** El GPS entrega lecturas cada 5 s; PublicarUbicacionRepartidorUseCase decide cuales se envian. */
        private const val INTERVALO_GPS_MILLIS = 5_000L

        /** Inicia o actualiza el envio hacia [pedidoIds]. Llamar con la app en pantalla. */
        fun compartir(context: Context, pedidoIds: Set<String>) {
            val intent = Intent(context, SeguimientoUbicacionService::class.java)
                .putExtra(EXTRA_PEDIDOS, pedidoIds.toTypedArray())
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // La app paso a segundo plano justo antes: se reintenta al volver a abrirla.
            }
        }

        fun detener(context: Context) {
            context.stopService(Intent(context, SeguimientoUbicacionService::class.java))
        }
    }
}
