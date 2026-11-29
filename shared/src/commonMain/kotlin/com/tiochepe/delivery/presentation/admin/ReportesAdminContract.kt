package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.domain.model.FiltroReporte
import com.tiochepe.delivery.domain.usecase.ArchivoCsv
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.EstadoCantidadUi

data class ReportesAdminState(
    val filtro: FiltroReporte = FiltroReporte.HOY,
    /** Ej. "23/11/2026 - 29/11/2026"; vacio hasta que se calcula el primer rango. */
    val rangoTexto: String = "",
    val reporteState: UiState<ReporteVentasUi> = UiState.Idle,
    val selectorRangoAbierto: Boolean = false
) {
    val puedeExportar: Boolean get() = reporteState is UiState.Success
}

data class ReporteVentasUi(
    val ventasTexto: String,
    val totalPedidos: Int,
    val pedidosEntregados: Int,
    val ticketPromedioTexto: String,
    val cantidades: List<EstadoCantidadUi>,
    val topProductos: List<ProductoVendidoUi>,
    val metodosPago: List<VentaMetodoPagoUi>
)

data class ProductoVendidoUi(
    val nombre: String,
    val cantidad: Int,
    val totalTexto: String
)

data class VentaMetodoPagoUi(
    val metodo: String,
    val etiqueta: String,
    val totalTexto: String
)

sealed interface ReportesAdminEvent {
    data object Cargar : ReportesAdminEvent
    data class ElegirFiltro(val filtro: FiltroReporte) : ReportesAdminEvent
    data object CerrarSelectorRango : ReportesAdminEvent
    /** Milisegundos UTC tal como los entrega el DateRangePicker. */
    data class ElegirRangoPersonalizado(val desdeUtcMillis: Long, val hastaUtcMillis: Long) : ReportesAdminEvent
    data object ExportarCsv : ReportesAdminEvent
}

sealed interface ReportesAdminEffect {
    data class ShowMessage(val message: String) : ReportesAdminEffect
    data class CompartirCsv(val archivo: ArchivoCsv) : ReportesAdminEffect
}
