package com.tiochepe.delivery.presentation.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.FiltroReporte
import com.tiochepe.delivery.domain.model.etiqueta
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.SectionTitle
import com.tiochepe.delivery.presentation.screen.StateContent
import com.tiochepe.delivery.presentation.screen.SummaryCard
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun ReportesAdminSection(
    state: ReportesAdminState,
    onEvent: (ReportesAdminEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(
            title = "Reportes",
            subtitle = "Ventas entregadas, pedidos y productos por fecha de creación."
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FiltroReporte.entries.forEach { filtro ->
                FilterChip(
                    selected = state.filtro == filtro,
                    onClick = { onEvent(ReportesAdminEvent.ElegirFiltro(filtro)) },
                    label = { Text(filtro.etiqueta()) }
                )
            }
        }
        if (state.rangoTexto.isNotEmpty()) {
            Text(
                text = "Periodo: ${state.rangoTexto}",
                style = MaterialTheme.typography.bodyMedium,
                color = TioChepePalette.MutedText
            )
        }
        StateContent(
            state = state.reporteState,
            emptyMessage = "No hay pedidos en este periodo.",
            onRetry = { onEvent(ReportesAdminEvent.Cargar) }
        ) { reporte ->
            ReporteContenido(reporte)
        }
        PrimaryButton(
            text = "Exportar CSV",
            enabled = state.puedeExportar,
            onClick = { onEvent(ReportesAdminEvent.ExportarCsv) },
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (state.selectorRangoAbierto) {
        SelectorRangoDialog(onEvent = onEvent)
    }
}

@Composable
private fun ReporteContenido(reporte: ReporteVentasUi) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SummaryCard(title = "Ventas entregadas", value = reporte.ventasTexto)
        SummaryCard(title = "Ticket promedio", value = reporte.ticketPromedioTexto)
        SummaryCard(
            title = "Pedidos",
            value = "${reporte.totalPedidos} en total · ${reporte.pedidosEntregados} entregados"
        )

        SectionTitle(title = "Pedidos por estado")
        reporte.cantidades.forEach { item ->
            SummaryCard(title = item.etiqueta, value = item.cantidad.toString())
        }

        SectionTitle(title = "Top 5 productos", subtitle = "Unidades vendidas en pedidos entregados.")
        if (reporte.topProductos.isEmpty()) {
            SummaryCard(title = "Productos", value = "Sin ventas entregadas")
        } else {
            reporte.topProductos.forEachIndexed { index, producto ->
                SummaryCard(
                    title = "${index + 1}. ${producto.nombre}",
                    value = "${producto.cantidad} und. · ${producto.totalTexto}"
                )
            }
        }

        SectionTitle(title = "Ventas por método de pago")
        reporte.metodosPago.forEach { metodo ->
            SummaryCard(title = metodo.etiqueta, value = metodo.totalTexto)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorRangoDialog(onEvent: (ReportesAdminEvent) -> Unit) {
    val pickerState = rememberDateRangePickerState()
    val desde = pickerState.selectedStartDateMillis
    val hasta = pickerState.selectedEndDateMillis
    DatePickerDialog(
        onDismissRequest = { onEvent(ReportesAdminEvent.CerrarSelectorRango) },
        confirmButton = {
            TextButton(
                enabled = desde != null && hasta != null,
                onClick = {
                    if (desde != null && hasta != null) {
                        onEvent(ReportesAdminEvent.ElegirRangoPersonalizado(desde, hasta))
                    }
                }
            ) { Text("Aplicar") }
        },
        dismissButton = {
            TextButton(onClick = { onEvent(ReportesAdminEvent.CerrarSelectorRango) }) { Text("Cancelar") }
        }
    ) {
        DateRangePicker(
            state = pickerState,
            title = { Text("Elige el rango", modifier = Modifier.fillMaxWidth()) },
            modifier = Modifier.weight(1f)
        )
    }
}
