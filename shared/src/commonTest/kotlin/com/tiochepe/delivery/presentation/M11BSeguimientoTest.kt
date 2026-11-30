package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeSeguimientoRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.LecturaUbicacion
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.SeguimientoPedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.usecase.CalcularEstadoSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CerrarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.FinalizarSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.ObservarSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import com.tiochepe.delivery.domain.usecase.PublicarUbicacionRepartidorUseCase
import com.tiochepe.delivery.domain.usecase.distanciaEnMetros
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEvent
import com.tiochepe.delivery.presentation.repartidor.RepartidorStateHolder
import com.tiochepe.delivery.presentation.seguimiento.MENSAJE_REPARTO_FINALIZADO
import com.tiochepe.delivery.presentation.seguimiento.MENSAJE_UBICACION_NO_DISPONIBLE
import com.tiochepe.delivery.presentation.seguimiento.SeguimientoClienteEvent
import com.tiochepe.delivery.presentation.seguimiento.SeguimientoClienteStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * M11B: seguimiento en vivo del repartidor (seguimiento/{pedidoId}).
 * La ubicacion solo se comparte durante el reparto (pedido en_camino).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class M11BSeguimientoTest {
    private val plaza = UbicacionEntrega(lat = -12.3988, lng = -74.8702)
    /** ~111 m al norte de [plaza]. */
    private val cuadras = UbicacionEntrega(lat = -12.3978, lng = -74.8702)

    private fun lectura(ubicacion: UbicacionEntrega, instante: Long, precision: Double = 8.0) =
        LecturaUbicacion(ubicacion = ubicacion, precisionMetros = precision, instanteMillis = instante)

    // --- Cuando enviar (cada 10 s o 30 m) ---

    @Test
    fun primera_lectura_se_envia_siempre() {
        val publicar = PublicarUbicacionRepartidorUseCase(FakeSeguimientoRepository())
        assertTrue(publicar.debePublicar(null, lectura(plaza, 0L)))
    }

    @Test
    fun sin_moverse_se_envia_cada_10_segundos() {
        val publicar = PublicarUbicacionRepartidorUseCase(FakeSeguimientoRepository())
        val anterior = lectura(plaza, 0L)
        assertFalse(publicar.debePublicar(anterior, lectura(plaza, 9_999L)))
        assertTrue(publicar.debePublicar(anterior, lectura(plaza, 10_000L)))
    }

    @Test
    fun moverse_30_metros_adelanta_el_envio_pero_respeta_el_minimo() {
        val publicar = PublicarUbicacionRepartidorUseCase(FakeSeguimientoRepository())
        val anterior = lectura(plaza, 0L)
        assertTrue(publicar.debePublicar(anterior, lectura(cuadras, 4_000L)))
        // Menos de 3 s desde el ultimo envio: se espera aunque se haya movido.
        assertFalse(publicar.debePublicar(anterior, lectura(cuadras, 2_000L)))
        // 20 m no alcanzan.
        val cerca = UbicacionEntrega(lat = -12.39862, lng = -74.8702)
        assertFalse(publicar.debePublicar(anterior, lectura(cerca, 4_000L)))
    }

    @Test
    fun lectura_invalida_no_se_envia() = runTest {
        val repositorio = FakeSeguimientoRepository()
        val publicar = PublicarUbicacionRepartidorUseCase(repositorio)
        val mala = lectura(UbicacionEntrega(Double.NaN, 0.0), 0L)
        assertFalse(publicar.debePublicar(null, mala))
        assertTrue(publicar(setOf("p1"), mala) is AppResult.Failure)
        assertNull(repositorio.seguimiento("p1"))
    }

    @Test
    fun precision_se_limita_al_rango_de_las_reglas() = runTest {
        val repositorio = FakeSeguimientoRepository(ahoraMillis = { 1_000L })
        val publicar = PublicarUbicacionRepartidorUseCase(repositorio)
        publicar(setOf("p1"), lectura(plaza, 0L, precision = 50_000.0))
        assertEquals(10_000.0, repositorio.seguimiento("p1")?.precisionMetros)
        publicar(setOf("p1"), lectura(plaza, 0L, precision = -3.0))
        assertEquals(0.0, repositorio.seguimiento("p1")?.precisionMetros)
    }

    @Test
    fun distancia_en_linea_recta_es_correcta() {
        assertEquals(0.0, distanciaEnMetros(plaza, plaza))
        val metros = distanciaEnMetros(plaza, cuadras)
        assertTrue(metros in 105.0..117.0, "Distancia inesperada: $metros")
    }

    // --- Repositorio fake ---

    @Test
    fun fake_publica_finaliza_y_respeta_quien_puede_escribir() = runTest {
        val repositorio = FakeSeguimientoRepository(ahoraMillis = { 5_000L }, puedeEscribir = { it == "mio" })
        assertTrue(repositorio.publicarUbicacion(setOf("mio", "ajeno"), plaza, 5.0) is AppResult.Success)
        assertNotNull(repositorio.seguimiento("mio"))
        assertNull(repositorio.seguimiento("ajeno"), "Otro repartidor no puede escribir")
        assertEquals(
            AppResult.Failure(AppError.PermissionDenied),
            repositorio.publicarUbicacion(setOf("ajeno"), plaza, 5.0)
        )
        assertEquals(setOf("mio"), repositorio.pedidosActivos)

        repositorio.finalizarSeguimientosActivos()
        assertEquals(true, repositorio.seguimiento("mio")?.finalizado)
        assertTrue(repositorio.pedidosActivos.isEmpty())
        // Finalizar un pedido que nunca se publico no falla.
        assertTrue(repositorio.finalizarSeguimiento("nunca") is AppResult.Success)
    }

    // --- Estado para el cliente ---

    private fun seguimiento(fecha: Long?, finalizado: Boolean = false) = SeguimientoPedido(
        pedidoId = "p1",
        ubicacion = cuadras,
        precisionMetros = 5.0,
        fechaActualizacionMillis = fecha,
        finalizado = finalizado
    )

    @Test
    fun ubicacion_reciente_muestra_pin_distancia_y_segundos() {
        val resumen = CalcularEstadoSeguimientoUseCase()(plaza, seguimiento(fecha = 100_000L), ahoraMillis = 115_400L)
        assertTrue(resumen.disponible)
        assertEquals(cuadras, resumen.repartidor)
        assertEquals(15L, resumen.segundosDesdeActualizacion)
        assertNotNull(resumen.distanciaMetros)
    }

    @Test
    fun ubicacion_de_mas_de_2_minutos_no_esta_disponible() {
        val calcular = CalcularEstadoSeguimientoUseCase()
        assertTrue(calcular(plaza, seguimiento(fecha = 0L), ahoraMillis = 120_000L).disponible)
        val vencida = calcular(plaza, seguimiento(fecha = 0L), ahoraMillis = 120_001L)
        assertFalse(vencida.disponible)
        assertNull(vencida.repartidor)
    }

    @Test
    fun sin_datos_finalizado_o_reloj_adelantado() {
        val calcular = CalcularEstadoSeguimientoUseCase()
        assertFalse(calcular(plaza, null, 0L).disponible)
        assertFalse(calcular(plaza, seguimiento(fecha = null), 0L).disponible)
        val fin = calcular(plaza, seguimiento(fecha = 0L, finalizado = true), 1_000L)
        assertFalse(fin.disponible)
        assertTrue(fin.finalizado)
        // Servidor unos segundos "en el futuro" respecto al telefono: se muestra 0 s.
        assertEquals(0L, calcular(plaza, seguimiento(fecha = 5_000L), 2_000L).segundosDesdeActualizacion)
        // Sin punto de entrega marcado no hay distancia.
        assertNull(calcular(null, seguimiento(fecha = 0L), 1_000L).distanciaMetros)
    }

    @Test
    fun distancia_se_formatea_en_metros_o_kilometros() {
        assertEquals("350 m", SeguimientoClienteStateHolder.formatearDistancia(349.6))
        assertEquals("1.2 km", SeguimientoClienteStateHolder.formatearDistancia(1_234.0))
        assertEquals("10.0 km", SeguimientoClienteStateHolder.formatearDistancia(9_990.0))
    }

    // --- Repartidor: solo comparte con pedidos en camino ---

    private fun pedido(id: String, estado: EstadoPedido, repartidorId: String? = null) = Pedido(
        id = id,
        clienteId = "cliente-demo",
        telefonoEntrega = "999888777",
        direccionEntrega = "Jr. Grau 120, Pampas",
        referenciaEntrega = "Frente a la plaza",
        ubicacionEntrega = plaza,
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = listOf(
            DetallePedido(
                productoId = FakeData.productos.first().id,
                nombreProducto = FakeData.productos.first().nombre,
                cantidad = 1,
                precioUnitarioCentimos = FakeData.productos.first().precioCentimos
            )
        ),
        totalCentimos = 1800L,
        estado = estado,
        repartidorId = repartidorId,
        repartidorNombre = repartidorId?.let { "Rosa Reparto" }
    )

    private fun pedidos(vararg pedidos: Pedido) = FakeOrderRepository(
        initialOrders = pedidos.toList(),
        operationDelayMillis = 0L,
        currentRepartidorId = "rep-10",
        currentRepartidorName = "Rosa Reparto"
    )

    /** Igual que firestore.rules: repartidor asignado y pedido en_camino. */
    private fun reglaEscritura(repositorio: FakeOrderRepository): (String) -> Boolean = { id ->
        repositorio.currentOrders().any { it.id == id && it.estado == EstadoPedido.EN_CAMINO && it.repartidorId == "rep-10" }
    }

    @Test
    fun repartidor_comparte_solo_pedidos_en_camino() = runTest {
        val repositorio = pedidos(
            pedido("listo", EstadoPedido.LISTO_ENTREGA),
            pedido("camino", EstadoPedido.EN_CAMINO, repartidorId = "rep-10")
        )
        val holder = RepartidorStateHolder(
            consultarPedidos = ConsultarPedidosPorRolUseCase(repositorio),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repositorio),
            scope = holderScope(),
            loadDelayMillis = 0L,
            finalizarSeguimiento = FinalizarSeguimientoUseCase(FakeSeguimientoRepository())
        )
        holder.onEvent(RepartidorScreenEvent.Load)
        advanceUntilIdle()
        assertEquals(setOf("camino"), holder.state.value.pedidosEnSeguimiento)

        holder.onEvent(RepartidorScreenEvent.MarcarEnCamino("listo"))
        advanceUntilIdle()
        assertEquals(setOf("camino", "listo"), holder.state.value.pedidosEnSeguimiento)

        // Al cerrar sesion se limpia: el servicio deja de compartir.
        holder.clearPrivateState()
        assertTrue(holder.state.value.pedidosEnSeguimiento.isEmpty())
    }

    @Test
    fun al_entregar_se_finaliza_el_seguimiento_y_se_deja_de_compartir() = runTest {
        val repositorio = pedidos(pedido("camino", EstadoPedido.EN_CAMINO, repartidorId = "rep-10"))
        val seguimiento = FakeSeguimientoRepository(ahoraMillis = { 1_000L }, puedeEscribir = reglaEscritura(repositorio))
        val holder = RepartidorStateHolder(
            consultarPedidos = ConsultarPedidosPorRolUseCase(repositorio),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repositorio),
            scope = holderScope(),
            loadDelayMillis = 0L,
            finalizarSeguimiento = FinalizarSeguimientoUseCase(seguimiento)
        )
        holder.onEvent(RepartidorScreenEvent.Load)
        advanceUntilIdle()
        PublicarUbicacionRepartidorUseCase(seguimiento)(holder.state.value.pedidosEnSeguimiento, lectura(cuadras, 0L))
        assertEquals(false, seguimiento.seguimiento("camino")?.finalizado)

        holder.onEvent(RepartidorScreenEvent.MarcarEntregado("camino"))
        advanceUntilIdle()

        assertEquals(EstadoPedido.ENTREGADO, repositorio.currentOrders().first().estado)
        assertEquals(true, seguimiento.seguimiento("camino")?.finalizado, "Se finaliza antes de cambiar el estado")
        assertTrue(holder.state.value.pedidosEnSeguimiento.isEmpty())
        // Ya entregado, las reglas no dejan volver a escribir la ubicacion.
        val despues = PublicarUbicacionRepartidorUseCase(seguimiento)(setOf("camino"), lectura(plaza, 20_000L))
        assertEquals(AppResult.Failure(AppError.PermissionDenied), despues)
    }

    @Test
    fun cerrar_sesion_finaliza_el_seguimiento_antes_de_salir() = runTest {
        val seguimiento = FakeSeguimientoRepository(ahoraMillis = { 1_000L })
        seguimiento.publicarUbicacion(setOf("camino"), plaza, 5.0)
        val auth = FakeAuthRepository(initialUserId = "rep-10", operationDelayMillis = 0L)

        val resultado = CerrarSesionUseCase(auth, FinalizarSeguimientoUseCase(seguimiento))()

        assertTrue(resultado is AppResult.Success)
        assertEquals(true, seguimiento.seguimiento("camino")?.finalizado)
        assertNull(auth.currentUserId.first())
    }

    @Test
    fun cerrar_sesion_sale_aunque_no_se_pueda_finalizar() = runTest {
        val seguimiento = FakeSeguimientoRepository(ahoraMillis = { 1_000L })
        seguimiento.publicarUbicacion(setOf("camino"), plaza, 5.0)
        seguimiento.errorForzado = AppError.NoConnection
        val auth = FakeAuthRepository(initialUserId = "rep-10", operationDelayMillis = 0L)

        assertTrue(CerrarSesionUseCase(auth, FinalizarSeguimientoUseCase(seguimiento))() is AppResult.Success)
        assertNull(auth.currentUserId.first())
    }

    // --- Cliente: "Ver en el mapa" ---

    private fun TestScope.holderCliente(
        repositorio: FakeOrderRepository,
        seguimiento: FakeSeguimientoRepository
    ) = SeguimientoClienteStateHolder(
        obtenerDetallePedido = ObtenerDetallePedidoUseCase(repositorio),
        observarSeguimiento = ObservarSeguimientoUseCase(seguimiento),
        scope = holderScope(),
        ahoraMillis = { testScheduler.currentTime }
    )

    @Test
    fun cliente_ve_al_repartidor_moverse_y_luego_ubicacion_no_disponible() = runTest {
        val repositorio = pedidos(pedido("camino", EstadoPedido.EN_CAMINO, repartidorId = "rep-10"))
        val seguimiento = FakeSeguimientoRepository(ahoraMillis = { testScheduler.currentTime })
        val holder = holderCliente(repositorio, seguimiento)

        holder.onEvent(SeguimientoClienteEvent.Abrir("camino"))
        runCurrent()
        assertEquals(plaza, holder.state.value.destino, "Pin del cliente desde privado/entrega")
        assertEquals(MENSAJE_UBICACION_NO_DISPONIBLE, holder.state.value.aviso, "Aun no hay posicion del repartidor")

        seguimiento.publicarUbicacion(setOf("camino"), cuadras, 5.0)
        runCurrent()
        assertEquals(cuadras, holder.state.value.repartidor)
        assertNull(holder.state.value.aviso)
        assertTrue(holder.state.value.distanciaTexto!!.contains(" m de tu punto de entrega"))
        assertEquals("Actualizado hace 0 s", holder.state.value.actualizadoTexto)

        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals("Actualizado hace 5 s", holder.state.value.actualizadoTexto)

        // El repartidor se mueve: el pin sigue la nueva posicion.
        seguimiento.publicarUbicacion(setOf("camino"), plaza, 5.0)
        runCurrent()
        assertEquals(plaza, holder.state.value.repartidor)

        // Sin datos nuevos por mas de 2 minutos.
        advanceTimeBy(121_000L)
        runCurrent()
        assertEquals(MENSAJE_UBICACION_NO_DISPONIBLE, holder.state.value.aviso)
        assertNull(holder.state.value.repartidor)
        assertNull(holder.state.value.actualizadoTexto)
        holder.onEvent(SeguimientoClienteEvent.Cerrar)
    }

    @Test
    fun cliente_ve_aviso_cuando_el_reparto_termina() = runTest {
        val repositorio = pedidos(pedido("camino", EstadoPedido.EN_CAMINO, repartidorId = "rep-10"))
        val seguimiento = FakeSeguimientoRepository(ahoraMillis = { testScheduler.currentTime })
        seguimiento.publicarUbicacion(setOf("camino"), cuadras, 5.0)
        val holder = holderCliente(repositorio, seguimiento)
        holder.onEvent(SeguimientoClienteEvent.Abrir("camino"))
        runCurrent()
        assertEquals(cuadras, holder.state.value.repartidor)

        seguimiento.finalizarSeguimiento("camino")
        runCurrent()
        assertEquals(MENSAJE_REPARTO_FINALIZADO, holder.state.value.aviso)
        assertNull(holder.state.value.repartidor)

        holder.onEvent(SeguimientoClienteEvent.Cerrar)
        assertNull(holder.state.value.pedidoId)
    }
}
