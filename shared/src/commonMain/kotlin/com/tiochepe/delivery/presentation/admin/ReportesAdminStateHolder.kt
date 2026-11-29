package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.FiltroReporte
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.RangoFechas
import com.tiochepe.delivery.domain.model.ReporteVentas
import com.tiochepe.delivery.domain.usecase.CalcularRangoFechasUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarReporteVentasUseCase
import com.tiochepe.delivery.domain.usecase.GenerarCsvReporteUseCase
import com.tiochepe.delivery.domain.usecase.formatoPeru
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.EstadoCantidadUi
import com.tiochepe.delivery.presentation.common.asLabel
import com.tiochepe.delivery.presentation.common.asSoles
import com.tiochepe.delivery.presentation.common.canRetryRead
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/** Reportes del admin: filtro por fecha, calculo y exportacion CSV. */
class ReportesAdminStateHolder(
    private val consultarReporte: ConsultarReporteVentasUseCase,
    private val calcularRango: CalcularRangoFechasUseCase = CalcularRangoFechasUseCase(),
    private val generarCsv: GenerarCsvReporteUseCase = GenerarCsvReporteUseCase(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) {
    private val _state = MutableStateFlow(ReportesAdminState())
    val state: StateFlow<ReportesAdminState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<ReportesAdminEffect>()
    val effects: SharedFlow<ReportesAdminEffect> = _effects.asSharedFlow()

    private var reporteActual: ReporteVentas? = null
    private var desdePersonalizado: LocalDate? = null
    private var hastaPersonalizado: LocalDate? = null
    private var cargaJob: Job? = null

    fun clearPrivateState() {
        cargaJob?.cancel()
        reporteActual = null
        desdePersonalizado = null
        hastaPersonalizado = null
        _state.value = ReportesAdminState()
    }

    fun onEvent(event: ReportesAdminEvent) {
        when (event) {
            ReportesAdminEvent.Cargar -> cargar(_state.value.filtro)
            is ReportesAdminEvent.ElegirFiltro -> elegirFiltro(event.filtro)
            ReportesAdminEvent.CerrarSelectorRango -> _state.update { it.copy(selectorRangoAbierto = false) }
            is ReportesAdminEvent.ElegirRangoPersonalizado -> elegirRango(event.desdeUtcMillis, event.hastaUtcMillis)
            ReportesAdminEvent.ExportarCsv -> exportar()
        }
    }

    private fun elegirFiltro(filtro: FiltroReporte) {
        if (filtro == FiltroReporte.PERSONALIZADO) {
            // No consulta hasta que el admin elija las dos fechas.
            _state.update { it.copy(selectorRangoAbierto = true) }
        } else {
            cargar(filtro)
        }
    }

    private fun elegirRango(desdeUtcMillis: Long, hastaUtcMillis: Long) {
        val desde = CalcularRangoFechasUseCase.fechaDesdeSelector(desdeUtcMillis)
        val hasta = CalcularRangoFechasUseCase.fechaDesdeSelector(hastaUtcMillis)
        if (hasta < desde) {
            scope.launch { showMessage(MENSAJE_RANGO_INVALIDO) }
            return
        }
        desdePersonalizado = desde
        hastaPersonalizado = hasta
        _state.update { it.copy(selectorRangoAbierto = false) }
        cargar(FiltroReporte.PERSONALIZADO)
    }

    private fun cargar(filtro: FiltroReporte) {
        val rango = calcularRango(filtro, desdePersonalizado, hastaPersonalizado)
        if (rango == null) {
            // Personalizado sin fechas elegidas: abrir el selector.
            _state.update { it.copy(selectorRangoAbierto = true) }
            return
        }
        cargaJob?.cancel()
        reporteActual = null
        _state.update {
            it.copy(filtro = filtro, rangoTexto = rango.texto(), reporteState = UiState.Loading)
        }
        cargaJob = scope.launch {
            when (val result = safeResult { consultarReporte(rango) }) {
                is AppResult.Failure -> {
                    _state.update { it.copy(reporteState = UiState.Error(result.error, result.error.canRetryRead())) }
                    showMessage(result.error.toUserMessage())
                }
                is AppResult.Success -> {
                    reporteActual = result.data
                    _state.update {
                        it.copy(
                            reporteState = if (result.data.totalPedidos == 0) UiState.Empty else UiState.Success(result.data.toUi())
                        )
                    }
                }
            }
        }
    }

    private fun exportar() {
        val reporte = reporteActual
        scope.launch {
            if (reporte == null || _state.value.reporteState !is UiState.Success) {
                showMessage(MENSAJE_SIN_DATOS)
                return@launch
            }
            val desde = calcularRango.fechaLocal(reporte.rango.desdeMillis)
            val hasta = calcularRango.fechaLocal(reporte.rango.hastaMillis - 1)
            _effects.emit(ReportesAdminEffect.CompartirCsv(generarCsv(reporte, desde, hasta)))
        }
    }

    private fun RangoFechas.texto(): String {
        val desde = calcularRango.fechaLocal(desdeMillis)
        val hasta = calcularRango.fechaLocal(hastaMillis - 1)
        return if (desde == hasta) desde.formatoPeru() else "${desde.formatoPeru()} - ${hasta.formatoPeru()}"
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(ReportesAdminEffect.ShowMessage(message))
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }

    companion object {
        const val MENSAJE_RANGO_INVALIDO = "La fecha final no puede ser anterior a la inicial."
        const val MENSAJE_SIN_DATOS = "No hay datos para exportar en este rango."
        const val MENSAJE_EXPORTAR_NO_DISPONIBLE = "Exportar CSV no está disponible en este dispositivo."
    }
}

fun ReporteVentas.toUi(): ReporteVentasUi = ReporteVentasUi(
    ventasTexto = ventasEntregadasCentimos.asSoles(),
    totalPedidos = totalPedidos,
    pedidosEntregados = pedidosEntregados,
    ticketPromedioTexto = ticketPromedioCentimos.asSoles(),
    cantidades = EstadoPedido.entries.map { estado ->
        EstadoCantidadUi(estado = estado, etiqueta = estado.asLabel(), cantidad = pedidosPorEstado[estado] ?: 0)
    },
    topProductos = topProductos.map { producto ->
        ProductoVendidoUi(nombre = producto.nombre, cantidad = producto.cantidad, totalTexto = producto.totalCentimos.asSoles())
    },
    metodosPago = ventasPorMetodoPago.map { (metodo, total) ->
        VentaMetodoPagoUi(metodo = metodo, etiqueta = MetodoPagoPedido.etiqueta(metodo), totalTexto = total.asSoles())
    }
)
