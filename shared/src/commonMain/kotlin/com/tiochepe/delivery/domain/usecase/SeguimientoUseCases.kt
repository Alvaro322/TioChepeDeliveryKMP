package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.LecturaUbicacion
import com.tiochepe.delivery.domain.model.SeguimientoPedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.repository.SeguimientoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * M11B: envia la posicion del repartidor cada [intervaloMillis] (10 s) o antes si se movio
 * [distanciaMetros] (30 m), sin bajar de [intervaloMinimoMillis] entre envios.
 */
class PublicarUbicacionRepartidorUseCase(
    private val seguimientoRepository: SeguimientoRepository,
    private val validarUbicacion: ValidarUbicacionUseCase = ValidarUbicacionUseCase(),
    private val intervaloMillis: Long = INTERVALO_ENVIO_MILLIS,
    private val intervaloMinimoMillis: Long = INTERVALO_MINIMO_MILLIS,
    private val distanciaMetros: Double = DISTANCIA_ENVIO_METROS
) {
    /** true si [nueva] debe enviarse comparada con la [ultimaEnviada]. */
    fun debePublicar(ultimaEnviada: LecturaUbicacion?, nueva: LecturaUbicacion): Boolean {
        if (!validarUbicacion.esValida(nueva.ubicacion)) return false
        if (ultimaEnviada == null) return true
        val transcurrido = nueva.instanteMillis - ultimaEnviada.instanteMillis
        if (transcurrido >= intervaloMillis) return true
        return transcurrido >= intervaloMinimoMillis &&
            distanciaEnMetros(ultimaEnviada.ubicacion, nueva.ubicacion) >= distanciaMetros
    }

    suspend operator fun invoke(pedidoIds: Set<String>, lectura: LecturaUbicacion): AppResult<Unit> {
        if (pedidoIds.isEmpty()) return AppResult.Success(Unit)
        if (!validarUbicacion.esValida(lectura.ubicacion)) {
            return AppResult.Failure(AppError.Validation("Ubicación inválida."))
        }
        val precision = lectura.precisionMetros.takeIf { it.isFinite() }
            ?.coerceIn(0.0, PRECISION_MAXIMA_METROS) ?: 0.0
        return seguimientoRepository.publicarUbicacion(pedidoIds, lectura.ubicacion, precision)
    }

    companion object {
        const val INTERVALO_ENVIO_MILLIS = 10_000L
        const val INTERVALO_MINIMO_MILLIS = 3_000L
        const val DISTANCIA_ENVIO_METROS = 30.0
        /** Mismo limite que firestore.rules (precision <= 10000). */
        const val PRECISION_MAXIMA_METROS = 10_000.0
    }
}

/**
 * M11B: marca el seguimiento como finalizado (al entregar o al cerrar sesion).
 * Sin conexion Firestore deja la escritura en cola; se espera como maximo [esperaMillis] para no trabar la UI.
 */
class FinalizarSeguimientoUseCase(
    private val seguimientoRepository: SeguimientoRepository,
    private val esperaMillis: Long = 3_000L
) {
    suspend operator fun invoke(pedidoId: String): AppResult<Unit> =
        withTimeoutOrNull(esperaMillis) { seguimientoRepository.finalizarSeguimiento(pedidoId) }
            ?: AppResult.Failure(AppError.Timeout)

    suspend fun todos(): AppResult<Unit> =
        withTimeoutOrNull(esperaMillis) { seguimientoRepository.finalizarSeguimientosActivos() }
            ?: AppResult.Failure(AppError.Timeout)
}

class ObservarSeguimientoUseCase(private val seguimientoRepository: SeguimientoRepository) {
    operator fun invoke(pedidoId: String): Flow<AppResult<SeguimientoPedido?>> =
        seguimientoRepository.observarSeguimiento(pedidoId)
}

/** M11B: lo que ve el cliente en el mapa. */
data class ResumenSeguimiento(
    /** Posicion del repartidor; null si no hay dato reciente. */
    val repartidor: UbicacionEntrega?,
    val disponible: Boolean,
    val finalizado: Boolean,
    /** Distancia en linea recta al punto de entrega; null si falta alguno de los dos puntos. */
    val distanciaMetros: Double?,
    val segundosDesdeActualizacion: Long?
)

/** M11B: distancia, antiguedad y si la ultima posicion aun sirve (maximo 2 minutos). */
class CalcularEstadoSeguimientoUseCase(
    private val antiguedadMaximaMillis: Long = ANTIGUEDAD_MAXIMA_MILLIS
) {
    operator fun invoke(
        destino: UbicacionEntrega?,
        seguimiento: SeguimientoPedido?,
        ahoraMillis: Long
    ): ResumenSeguimiento {
        val fecha = seguimiento?.fechaActualizacionMillis
        if (seguimiento == null || fecha == null) {
            return ResumenSeguimiento(
                repartidor = null,
                disponible = false,
                finalizado = false,
                distanciaMetros = null,
                segundosDesdeActualizacion = null
            )
        }
        // Los relojes del telefono y del servidor pueden diferir unos segundos: nunca "hace -3 s".
        val antiguedad = (ahoraMillis - fecha).coerceAtLeast(0L)
        val segundos = antiguedad / 1_000L
        if (seguimiento.finalizado || antiguedad > antiguedadMaximaMillis) {
            return ResumenSeguimiento(
                repartidor = null,
                disponible = false,
                finalizado = seguimiento.finalizado,
                distanciaMetros = null,
                segundosDesdeActualizacion = segundos
            )
        }
        return ResumenSeguimiento(
            repartidor = seguimiento.ubicacion,
            disponible = true,
            finalizado = false,
            distanciaMetros = destino?.let { distanciaEnMetros(it, seguimiento.ubicacion) },
            segundosDesdeActualizacion = segundos
        )
    }

    companion object {
        const val ANTIGUEDAD_MAXIMA_MILLIS = 2 * 60 * 1_000L
    }
}

private const val RADIO_TIERRA_METROS = 6_371_000.0

/** Distancia en linea recta (formula de haversine) entre dos puntos, en metros. */
fun distanciaEnMetros(a: UbicacionEntrega, b: UbicacionEntrega): Double {
    val lat1 = a.lat.enRadianes()
    val lat2 = b.lat.enRadianes()
    val dLat = (b.lat - a.lat).enRadianes()
    val dLng = (b.lng - a.lng).enRadianes()
    val h = sin(dLat / 2) * sin(dLat / 2) + cos(lat1) * cos(lat2) * sin(dLng / 2) * sin(dLng / 2)
    return 2 * RADIO_TIERRA_METROS * asin(min(1.0, sqrt(h)))
}

private fun Double.enRadianes(): Double = this * PI / 180.0
