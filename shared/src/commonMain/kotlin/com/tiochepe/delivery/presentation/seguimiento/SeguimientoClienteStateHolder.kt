package com.tiochepe.delivery.presentation.seguimiento

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.SeguimientoPedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.usecase.CalcularEstadoSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.ObservarSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * M11B: el cliente sigue al repartidor. Escucha seguimiento/{pedidoId} (addSnapshotListener en Android)
 * y recalcula cada segundo "actualizado hace X s"; si el dato tiene mas de 2 minutos muestra
 * "Ubicacion no disponible por el momento".
 */
@OptIn(ExperimentalTime::class)
class SeguimientoClienteStateHolder(
    private val obtenerDetallePedido: ObtenerDetallePedidoUseCase,
    private val observarSeguimiento: ObservarSeguimientoUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val calcularEstado: CalcularEstadoSeguimientoUseCase = CalcularEstadoSeguimientoUseCase(),
    private val ahoraMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val refrescoMillis: Long = 1_000L
) {
    private val _state = MutableStateFlow(SeguimientoClienteState())
    val state: StateFlow<SeguimientoClienteState> = _state.asStateFlow()

    private var trabajos: List<Job> = emptyList()
    private var ultimo: SeguimientoPedido? = null
    private var errorLectura = false

    fun onEvent(event: SeguimientoClienteEvent) {
        when (event) {
            is SeguimientoClienteEvent.Abrir -> abrir(event.pedidoId)
            SeguimientoClienteEvent.Cerrar -> clearPrivateState()
        }
    }

    /** Cierra el mapa y deja de escuchar (tambien al cerrar sesion). */
    fun clearPrivateState() {
        trabajos.forEach { it.cancel() }
        trabajos = emptyList()
        ultimo = null
        errorLectura = false
        _state.value = SeguimientoClienteState()
    }

    private fun abrir(pedidoId: String) {
        clearPrivateState()
        _state.value = SeguimientoClienteState(pedidoId = pedidoId, cargando = true)
        val destino = scope.launch {
            val ubicacion = cargarDestino(pedidoId)
            _state.update { if (it.pedidoId == pedidoId) it.copy(destino = ubicacion) else it }
            recalcular(pedidoId)
        }
        val escucha = scope.launch {
            observarSeguimiento(pedidoId)
                .catch { emit(AppResult.Failure(com.tiochepe.delivery.core.AppError.ServerError)) }
                .collect { resultado ->
                    when (resultado) {
                        is AppResult.Success -> {
                            errorLectura = false
                            ultimo = resultado.data
                        }
                        is AppResult.Failure -> errorLectura = true
                    }
                    recalcular(pedidoId)
                }
        }
        val reloj = scope.launch {
            while (true) {
                delay(refrescoMillis)
                recalcular(pedidoId)
            }
        }
        trabajos = listOf(destino, escucha, reloj)
    }

    private suspend fun cargarDestino(pedidoId: String): UbicacionEntrega? = try {
        (obtenerDetallePedido(pedidoId, RolUsuario.CLIENTE) as? AppResult.Success)?.data?.ubicacionEntrega
    } catch (cancelacion: CancellationException) {
        throw cancelacion
    } catch (_: Throwable) {
        null
    }

    private fun recalcular(pedidoId: String) {
        _state.update { actual ->
            if (actual.pedidoId != pedidoId) return@update actual
            val resumen = calcularEstado(actual.destino, if (errorLectura) null else ultimo, ahoraMillis())
            val aviso = when {
                resumen.finalizado -> MENSAJE_REPARTO_FINALIZADO
                !resumen.disponible -> MENSAJE_UBICACION_NO_DISPONIBLE
                else -> null
            }
            actual.copy(
                cargando = false,
                repartidor = resumen.repartidor,
                distanciaTexto = when {
                    !resumen.disponible -> null
                    resumen.distanciaMetros == null -> "Sin punto de entrega marcado en el mapa."
                    else -> "A ${formatearDistancia(resumen.distanciaMetros)} de tu punto de entrega (en línea recta)"
                },
                actualizadoTexto = resumen.segundosDesdeActualizacion
                    ?.takeIf { resumen.disponible }
                    ?.let { segundos -> "Actualizado hace $segundos s" },
                aviso = aviso
            )
        }
    }

    companion object {
        /** "350 m" o "1.2 km". */
        fun formatearDistancia(metros: Double): String {
            if (metros < 1_000.0) return "${metros.roundToLong()} m"
            val decimas = (metros / 100.0).roundToLong()
            return "${decimas / 10}.${decimas % 10} km"
        }
    }
}
