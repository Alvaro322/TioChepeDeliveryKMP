@file:OptIn(ExperimentalTime::class)

package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.FiltroReporte
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RangoFechas
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

/** Hora fija para las pruebas: domingo 29/11/2026 15:00 en Lima (UTC-5). */
internal val ZONA_LIMA = TimeZone.of("America/Lima")

internal fun limaMillis(anio: Int, mes: Int, dia: Int, hora: Int = 0, minuto: Int = 0): Long =
    LocalDateTime(anio, mes, dia, hora, minuto).toInstant(ZONA_LIMA).toEpochMilliseconds()

internal val AHORA_MILLIS = limaMillis(2026, 11, 29, 15)

internal fun pedidoReporte(
    id: String,
    estado: EstadoPedido,
    metodoPago: String = MetodoPagoPedido.EFECTIVO,
    fechaCreacionMillis: Long? = AHORA_MILLIS,
    detalles: List<DetallePedido> = emptyList()
): Pedido = Pedido(
    id = id,
    clienteId = "cliente-demo",
    metodoPago = metodoPago,
    observaciones = "",
    detalles = detalles,
    totalCentimos = detalles.sumOf { it.precioUnitarioCentimos * it.cantidad },
    estado = estado,
    fechaCreacionMillis = fechaCreacionMillis
)

internal fun detalle(productoId: String, cantidad: Int, precio: Long, nombre: String = productoId) =
    DetallePedido(productoId = productoId, nombreProducto = nombre, cantidad = cantidad, precioUnitarioCentimos = precio)

class ReporteVentasUseCaseTest {
    private val rango = RangoFechas(limaMillis(2026, 11, 29), limaMillis(2026, 11, 30))
    private val calcular = CalcularReporteVentasUseCase()
    private val calcularRango = CalcularRangoFechasUseCase(zona = ZONA_LIMA, reloj = { AHORA_MILLIS })

    // ---------- Calculo del reporte ----------

    @Test
    fun ventas_y_ticket_promedio_cuentan_solo_pedidos_entregados() {
        val pedidos = listOf(
            pedidoReporte("p1", EstadoPedido.ENTREGADO, detalles = listOf(detalle("pollo-cuarto", 2, 1500L))),
            pedidoReporte("p2", EstadoPedido.ENTREGADO, detalles = listOf(detalle("gaseosa-15", 1, 801L))),
            pedidoReporte("p3", EstadoPedido.CANCELADO, detalles = listOf(detalle("pollo-entero", 1, 5500L))),
            pedidoReporte("p4", EstadoPedido.EN_CAMINO, detalles = listOf(detalle("pollo-entero", 1, 5500L)))
        )

        val reporte = calcular(pedidos, rango)

        assertEquals(4, reporte.totalPedidos)
        assertEquals(2, reporte.pedidosEntregados)
        assertEquals(3801L, reporte.ventasEntregadasCentimos)
        // 3801 / 2 = 1900.5 -> se redondea a 1901 centimos.
        assertEquals(1901L, reporte.ticketPromedioCentimos)
        assertEquals(rango, reporte.rango)
    }

    @Test
    fun cuenta_pedidos_por_cada_estado_incluido_cancelado() {
        val pedidos = listOf(
            pedidoReporte("p1", EstadoPedido.RECIBIDO),
            pedidoReporte("p2", EstadoPedido.RECIBIDO),
            pedidoReporte("p3", EstadoPedido.CANCELADO),
            pedidoReporte("p4", EstadoPedido.ENTREGADO)
        )

        val reporte = calcular(pedidos, rango)

        assertEquals(EstadoPedido.entries.toSet(), reporte.pedidosPorEstado.keys)
        assertEquals(2, reporte.pedidosPorEstado[EstadoPedido.RECIBIDO])
        assertEquals(1, reporte.pedidosPorEstado[EstadoPedido.CANCELADO])
        assertEquals(1, reporte.pedidosPorEstado[EstadoPedido.ENTREGADO])
        assertEquals(0, reporte.pedidosPorEstado[EstadoPedido.EN_PREPARACION])
    }

    @Test
    fun sin_entregados_el_ticket_es_cero_y_no_hay_top() {
        val reporte = calcular(listOf(pedidoReporte("p1", EstadoPedido.RECIBIDO, detalles = listOf(detalle("a", 1, 1000L)))), rango)

        assertEquals(0L, reporte.ventasEntregadasCentimos)
        assertEquals(0L, reporte.ticketPromedioCentimos)
        assertTrue(reporte.topProductos.isEmpty())
        assertEquals(listOf(0L, 0L, 0L), reporte.ventasPorMetodoPago.values.toList())
    }

    @Test
    fun top_5_suma_unidades_de_varios_pedidos_y_desempata_por_monto_y_nombre() {
        val pedidos = listOf(
            pedidoReporte(
                "p1", EstadoPedido.ENTREGADO,
                detalles = listOf(detalle("a", 3, 1000L), detalle("b", 1, 500L), detalle("c", 2, 900L))
            ),
            pedidoReporte(
                "p2", EstadoPedido.ENTREGADO,
                detalles = listOf(detalle("b", 3, 500L), detalle("d", 2, 900L), detalle("e", 1, 100L), detalle("f", 1, 200L))
            ),
            // Cancelado: no suma al top aunque tenga muchas unidades.
            pedidoReporte("p3", EstadoPedido.CANCELADO, detalles = listOf(detalle("g", 50, 100L)))
        )

        val top = calcular(pedidos, rango).topProductos

        assertEquals(5, top.size)
        // b: 4 und; a: 3 und; c y d: 2 und y mismo monto -> por nombre; f gana a e por monto.
        assertEquals(listOf("b", "a", "c", "d", "f"), top.map { it.productoId })
        assertEquals(4, top[0].cantidad)
        assertEquals(2000L, top[0].totalCentimos)
    }

    @Test
    fun ventas_por_metodo_de_pago_en_orden_efectivo_yape_plin() {
        val pedidos = listOf(
            pedidoReporte("p1", EstadoPedido.ENTREGADO, MetodoPagoPedido.YAPE, detalles = listOf(detalle("a", 1, 2000L))),
            pedidoReporte("p2", EstadoPedido.ENTREGADO, " Yape ", detalles = listOf(detalle("a", 1, 1000L))),
            pedidoReporte("p3", EstadoPedido.ENTREGADO, MetodoPagoPedido.EFECTIVO, detalles = listOf(detalle("a", 1, 1500L))),
            pedidoReporte("p4", EstadoPedido.CONFIRMADO, MetodoPagoPedido.PLIN, detalles = listOf(detalle("a", 1, 9999L)))
        )

        val porMetodo = calcular(pedidos, rango).ventasPorMetodoPago

        assertEquals(listOf("efectivo", "yape", "plin"), porMetodo.keys.toList())
        assertEquals(1500L, porMetodo["efectivo"])
        assertEquals(3000L, porMetodo["yape"])
        assertEquals(0L, porMetodo["plin"])
    }

    // ---------- Rango de fechas ----------

    @Test
    fun hoy_va_desde_la_medianoche_local_hasta_la_siguiente() {
        val rangoHoy = calcularRango(FiltroReporte.HOY)
        assertEquals(RangoFechas(limaMillis(2026, 11, 29), limaMillis(2026, 11, 30)), rangoHoy)
    }

    @Test
    fun ultimos_7_dias_incluye_hoy_y_los_6_anteriores() {
        assertEquals(
            RangoFechas(limaMillis(2026, 11, 23), limaMillis(2026, 11, 30)),
            calcularRango(FiltroReporte.ULTIMOS_7_DIAS)
        )
    }

    @Test
    fun este_mes_empieza_el_dia_1() {
        assertEquals(
            RangoFechas(limaMillis(2026, 11, 1), limaMillis(2026, 11, 30)),
            calcularRango(FiltroReporte.ESTE_MES)
        )
    }

    @Test
    fun hoy_usa_la_zona_local_y_no_utc() {
        // 29/11 a las 21:00 en Lima ya es 30/11 en UTC; el reporte debe seguir siendo del 29.
        val nocheLima = CalcularRangoFechasUseCase(zona = ZONA_LIMA, reloj = { limaMillis(2026, 11, 29, 21) })
        assertEquals(limaMillis(2026, 11, 29), nocheLima(FiltroReporte.HOY)?.desdeMillis)
    }

    @Test
    fun personalizado_incluye_el_dia_final_y_rechaza_rangos_invalidos() {
        val desde = LocalDate(2026, 11, 10)
        val hasta = LocalDate(2026, 11, 12)

        assertEquals(
            RangoFechas(limaMillis(2026, 11, 10), limaMillis(2026, 11, 13)),
            calcularRango(FiltroReporte.PERSONALIZADO, desde, hasta)
        )
        assertEquals(
            RangoFechas(limaMillis(2026, 11, 10), limaMillis(2026, 11, 11)),
            calcularRango(FiltroReporte.PERSONALIZADO, desde, desde)
        )
        assertNull(calcularRango(FiltroReporte.PERSONALIZADO, hasta, desde))
        assertNull(calcularRango(FiltroReporte.PERSONALIZADO, desde, null))
    }

    @Test
    fun fecha_del_selector_se_lee_en_utc() {
        val medianocheUtc = LocalDateTime(2026, 11, 10, 0, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
        assertEquals(LocalDate(2026, 11, 10), CalcularRangoFechasUseCase.fechaDesdeSelector(medianocheUtc))
    }

    // ---------- Consulta con repositorio fake ----------

    @Test
    fun consulta_filtra_por_fecha_de_creacion_en_el_fake() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(
                pedidoReporte("ayer", EstadoPedido.ENTREGADO, fechaCreacionMillis = limaMillis(2026, 11, 28, 23, 59), detalles = listOf(detalle("a", 1, 1000L))),
                pedidoReporte("inicio", EstadoPedido.ENTREGADO, fechaCreacionMillis = limaMillis(2026, 11, 29), detalles = listOf(detalle("a", 1, 2000L))),
                pedidoReporte("tarde", EstadoPedido.RECIBIDO, fechaCreacionMillis = limaMillis(2026, 11, 29, 14), detalles = listOf(detalle("a", 1, 3000L))),
                pedidoReporte("manana", EstadoPedido.ENTREGADO, fechaCreacionMillis = limaMillis(2026, 11, 30), detalles = listOf(detalle("a", 1, 4000L))),
                pedidoReporte("sin-fecha", EstadoPedido.ENTREGADO, fechaCreacionMillis = null, detalles = listOf(detalle("a", 1, 5000L)))
            ),
            operationDelayMillis = 0L
        )

        val result = ConsultarReporteVentasUseCase(repository)(rango)

        assertTrue(result is AppResult.Success)
        assertEquals(2, result.data.totalPedidos)
        assertEquals(2000L, result.data.ventasEntregadasCentimos)
        val pedidos = (repository.consultarPedidosPorFecha(rango.desdeMillis, rango.hastaMillis) as AppResult.Success).data
        assertEquals(listOf("tarde", "inicio"), pedidos.map { it.id })
    }

    @Test
    fun consulta_propaga_error_de_lectura_y_rechaza_rango_vacio() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L, initialReadFailureMode = FakeFailureMode.NO_CONNECTION)
        val consultar = ConsultarReporteVentasUseCase(repository)

        val error = consultar(rango)
        assertTrue(error is AppResult.Failure)
        assertEquals(AppError.NoConnection, error.error)

        val invalido = consultar(RangoFechas(rango.hastaMillis, rango.desdeMillis))
        assertTrue(invalido is AppResult.Failure)
        assertTrue(invalido.error is AppError.Validation)
    }

    @Test
    fun pedido_creado_en_el_fake_recibe_fecha_de_creacion() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L, reloj = { AHORA_MILLIS })
        val creado = repository.createOrder(pedidoReporte("", EstadoPedido.RECIBIDO, fechaCreacionMillis = null, detalles = listOf(detalle("a", 1, 1000L))))

        assertTrue(creado is AppResult.Success)
        assertEquals(AHORA_MILLIS, creado.data.fechaCreacionMillis)
    }

    // ---------- CSV ----------

    @Test
    fun csv_incluye_indicadores_estados_top_y_metodos_y_escapa_comas() {
        val reporte = calcular(
            listOf(
                pedidoReporte(
                    "p1", EstadoPedido.ENTREGADO, MetodoPagoPedido.PLIN,
                    detalles = listOf(detalle("combo", 2, 1850L, nombre = "Combo \"familiar\", papas"))
                ),
                pedidoReporte("p2", EstadoPedido.CANCELADO, detalles = listOf(detalle("a", 1, 1000L)))
            ),
            rango
        )

        val csv = GenerarCsvReporteUseCase()(reporte, LocalDate(2026, 11, 29), LocalDate(2026, 11, 29))
        val lineas = csv.contenido.lines()

        assertEquals("reporte_ventas_2026-11-29_2026-11-29.csv", csv.nombreArchivo)
        assertTrue("Desde,29/11/2026" in lineas)
        assertTrue("Ventas entregadas (S/),37.00" in lineas)
        assertTrue("Pedidos en el rango,2" in lineas)
        assertTrue("Ticket promedio (S/),37.00" in lineas)
        assertTrue("cancelado,1" in lineas)
        assertTrue("\"Combo \"\"familiar\"\", papas\",2,37.00" in lineas)
        assertTrue("Plin,37.00" in lineas)
        assertTrue("Efectivo,0.00" in lineas)
        // Sin datos personales del cliente.
        assertTrue("cliente-demo" !in csv.contenido)
    }
}
