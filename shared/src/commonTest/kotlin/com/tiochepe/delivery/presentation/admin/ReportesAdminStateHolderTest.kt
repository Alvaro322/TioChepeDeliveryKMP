@file:OptIn(ExperimentalTime::class)

package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.FiltroReporte
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.usecase.AHORA_MILLIS
import com.tiochepe.delivery.domain.usecase.CalcularRangoFechasUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarReporteVentasUseCase
import com.tiochepe.delivery.domain.usecase.ZONA_LIMA
import com.tiochepe.delivery.domain.usecase.detalle
import com.tiochepe.delivery.domain.usecase.limaMillis
import com.tiochepe.delivery.domain.usecase.pedidoReporte
import com.tiochepe.delivery.presentation.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalCoroutinesApi::class)
class ReportesAdminStateHolderTest {

    private val pedidosDemo = listOf(
        pedidoReporte(
            "hoy-1", EstadoPedido.ENTREGADO, MetodoPagoPedido.YAPE,
            fechaCreacionMillis = limaMillis(2026, 11, 29, 12),
            detalles = listOf(detalle("pollo-medio", 1, 2800L, "1/2 Pollo a la Brasa"))
        ),
        pedidoReporte(
            "hoy-2", EstadoPedido.RECIBIDO,
            fechaCreacionMillis = limaMillis(2026, 11, 29, 13),
            detalles = listOf(detalle("gaseosa-15", 1, 800L, "Gaseosa 1.5 L"))
        ),
        pedidoReporte(
            "dia-10", EstadoPedido.ENTREGADO, MetodoPagoPedido.PLIN,
            fechaCreacionMillis = limaMillis(2026, 11, 10, 20),
            detalles = listOf(detalle("pollo-entero", 1, 5500L, "Pollo entero familiar"))
        )
    )

    @Test
    fun cargar_muestra_el_reporte_de_hoy() = runTest {
        val holder = holder(this)

        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()

        val state = holder.state.value
        assertEquals(FiltroReporte.HOY, state.filtro)
        assertEquals("29/11/2026", state.rangoTexto)
        val reporte = (state.reporteState as UiState.Success).data
        assertEquals(2, reporte.totalPedidos)
        assertEquals(1, reporte.pedidosEntregados)
        assertEquals("S/ 28.00", reporte.ventasTexto)
        assertEquals("S/ 28.00", reporte.ticketPromedioTexto)
        assertEquals(listOf("1/2 Pollo a la Brasa"), reporte.topProductos.map { it.nombre })
        assertEquals(listOf("Efectivo", "Yape", "Plin"), reporte.metodosPago.map { it.etiqueta })
        assertTrue(state.puedeExportar)
    }

    @Test
    fun este_mes_incluye_pedidos_de_dias_anteriores() = runTest {
        val holder = holder(this)

        holder.onEvent(ReportesAdminEvent.ElegirFiltro(FiltroReporte.ESTE_MES))
        advanceUntilIdle()

        val state = holder.state.value
        assertEquals("01/11/2026 - 29/11/2026", state.rangoTexto)
        val reporte = (state.reporteState as UiState.Success).data
        assertEquals(3, reporte.totalPedidos)
        assertEquals("S/ 83.00", reporte.ventasTexto)
    }

    @Test
    fun personalizado_abre_selector_y_carga_el_rango_elegido() = runTest {
        val holder = holder(this)

        holder.onEvent(ReportesAdminEvent.ElegirFiltro(FiltroReporte.PERSONALIZADO))
        advanceUntilIdle()
        assertTrue(holder.state.value.selectorRangoAbierto)
        assertEquals(UiState.Idle, holder.state.value.reporteState)

        holder.onEvent(ReportesAdminEvent.ElegirRangoPersonalizado(utc(2026, 11, 10), utc(2026, 11, 10)))
        advanceUntilIdle()

        val state = holder.state.value
        assertFalse(state.selectorRangoAbierto)
        assertEquals(FiltroReporte.PERSONALIZADO, state.filtro)
        assertEquals("10/11/2026", state.rangoTexto)
        val reporte = (state.reporteState as UiState.Success).data
        assertEquals(1, reporte.totalPedidos)
        assertEquals("S/ 55.00", reporte.metodosPago.first { it.metodo == MetodoPagoPedido.PLIN }.totalTexto)
    }

    @Test
    fun cancelar_selector_conserva_el_filtro_anterior() = runTest {
        val holder = holder(this)
        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()

        holder.onEvent(ReportesAdminEvent.ElegirFiltro(FiltroReporte.PERSONALIZADO))
        holder.onEvent(ReportesAdminEvent.CerrarSelectorRango)
        advanceUntilIdle()

        assertFalse(holder.state.value.selectorRangoAbierto)
        assertEquals(FiltroReporte.HOY, holder.state.value.filtro)
        assertTrue(holder.state.value.reporteState is UiState.Success)
    }

    @Test
    fun rango_invertido_muestra_mensaje_y_no_consulta() = runTest {
        val holder = holder(this)
        val efectos = recolectarEfectos(holder)

        holder.onEvent(ReportesAdminEvent.ElegirFiltro(FiltroReporte.PERSONALIZADO))
        holder.onEvent(ReportesAdminEvent.ElegirRangoPersonalizado(utc(2026, 11, 12), utc(2026, 11, 10)))
        advanceUntilIdle()

        assertEquals(UiState.Idle, holder.state.value.reporteState)
        assertEquals(
            listOf<ReportesAdminEffect>(ReportesAdminEffect.ShowMessage(ReportesAdminStateHolder.MENSAJE_RANGO_INVALIDO)),
            efectos
        )
    }

    @Test
    fun exportar_emite_el_csv_del_reporte_actual() = runTest {
        val holder = holder(this)
        val efectos = recolectarEfectos(holder)
        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()

        holder.onEvent(ReportesAdminEvent.ExportarCsv)
        advanceUntilIdle()

        val compartir = efectos.filterIsInstance<ReportesAdminEffect.CompartirCsv>().single()
        assertEquals("reporte_ventas_2026-11-29_2026-11-29.csv", compartir.archivo.nombreArchivo)
        assertTrue("Ventas entregadas (S/),28.00" in compartir.archivo.contenido.lines())
    }

    @Test
    fun periodo_sin_pedidos_queda_vacio_y_no_exporta() = runTest {
        val holder = holder(this, FakeOrderRepository(operationDelayMillis = 0L))
        val efectos = recolectarEfectos(holder)

        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()
        holder.onEvent(ReportesAdminEvent.ExportarCsv)
        advanceUntilIdle()

        assertEquals(UiState.Empty, holder.state.value.reporteState)
        assertFalse(holder.state.value.puedeExportar)
        assertEquals(
            listOf<ReportesAdminEffect>(ReportesAdminEffect.ShowMessage(ReportesAdminStateHolder.MENSAJE_SIN_DATOS)),
            efectos
        )
    }

    @Test
    fun error_de_lectura_es_recuperable() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = pedidosDemo,
            operationDelayMillis = 0L,
            initialReadFailureMode = FakeFailureMode.NO_CONNECTION
        )
        val holder = holder(this, orders)

        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()
        val error = holder.state.value.reporteState
        assertTrue(error is UiState.Error && error.canRetry)

        orders.setReadFailureMode(FakeFailureMode.NONE)
        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()
        assertTrue(holder.state.value.reporteState is UiState.Success)
    }

    @Test
    fun clear_private_state_borra_el_reporte() = runTest {
        val holder = holder(this)
        holder.onEvent(ReportesAdminEvent.Cargar)
        advanceUntilIdle()

        holder.clearPrivateState()

        assertEquals(ReportesAdminState(), holder.state.value)
    }

    private fun holder(
        scope: CoroutineScope,
        orders: FakeOrderRepository = FakeOrderRepository(initialOrders = pedidosDemo, operationDelayMillis = 0L)
    ) = ReportesAdminStateHolder(
        consultarReporte = ConsultarReporteVentasUseCase(orders),
        calcularRango = CalcularRangoFechasUseCase(zona = ZONA_LIMA, reloj = { AHORA_MILLIS }),
        scope = scope
    )

    private fun TestScope.recolectarEfectos(holder: ReportesAdminStateHolder): MutableList<ReportesAdminEffect> {
        val efectos = mutableListOf<ReportesAdminEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { holder.effects.toList(efectos) }
        return efectos
    }

    /** Medianoche UTC, como la entrega el DateRangePicker. */
    private fun utc(anio: Int, mes: Int, dia: Int): Long =
        LocalDateTime(anio, mes, dia, 0, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
}
