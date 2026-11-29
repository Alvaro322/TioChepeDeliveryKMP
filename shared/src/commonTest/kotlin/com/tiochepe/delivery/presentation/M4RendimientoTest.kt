package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.HistorialEstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarDisponibilidadProductoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarProductosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.EliminarProductoUseCase
import com.tiochepe.delivery.domain.usecase.GenerarResumenItemsUseCase
import com.tiochepe.delivery.domain.usecase.GuardarProductoUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import com.tiochepe.delivery.presentation.admin.AdministradorScreenEvent
import com.tiochepe.delivery.presentation.admin.AdministradorStateHolder
import com.tiochepe.delivery.presentation.common.toUiForRole
import com.tiochepe.delivery.presentation.detalle.DetallePedidoEvent
import com.tiochepe.delivery.presentation.detalle.DetallePedidoStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class M4RendimientoTest {

    private val generarResumen = GenerarResumenItemsUseCase()

    // --- Resumen de items ---

    @Test
    fun resumen_items_formato_y_cantidad_total() {
        val resumen = generarResumen(
            listOf(detalle("p1", "Pollo 1/4", 2), detalle("p2", "Gaseosa", 1))
        )
        assertEquals("2x Pollo 1/4, 1x Gaseosa", resumen.texto)
        assertEquals(3, resumen.cantidad)
    }

    @Test
    fun resumen_items_largo_se_recorta_al_limite_de_las_reglas() {
        val detalles = (1..60).map { detalle("p$it", "Producto con nombre largo $it", 1) }
        val resumen = generarResumen(detalles)
        assertTrue(resumen.texto.length <= GenerarResumenItemsUseCase.MAX_LONGITUD)
        assertTrue(resumen.texto.endsWith("..."))
        assertEquals(60, resumen.cantidad)
    }

    // --- Listas ligeras y detalle ---

    @Test
    fun crear_pedido_guarda_resumen_y_la_lista_no_trae_items_ni_historial() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val creado = repository.createOrder(nuevoPedido(detalle("p1", "Pollo 1/4", 2), detalle("p2", "Gaseosa", 1)))
        assertTrue(creado is AppResult.Success)
        assertEquals("2x Pollo 1/4, 1x Gaseosa", creado.data.resumenItems)
        assertEquals(3, creado.data.cantidadItems)

        val lista = repository.observeMyOrders().first()
        assertTrue(lista is AppResult.Success)
        val enLista = lista.data.single()
        assertTrue(enLista.detalles.isEmpty())
        assertTrue(enLista.historial.isEmpty())
        assertEquals("2x Pollo 1/4, 1x Gaseosa", enLista.resumenItems)
        assertEquals(0, repository.lecturasDetalle)

        val ui = enLista.toUiForRole(RolUsuario.CLIENTE)
        assertTrue(ui.productos.isEmpty())
        assertEquals("2x Pollo 1/4, 1x Gaseosa", ui.resumenProductos)
        assertEquals(3, ui.cantidadItems)
    }

    @Test
    fun detalle_trae_items_e_historial() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val creado = repository.createOrder(nuevoPedido(detalle("p1", "Pollo 1/4", 2))) as AppResult.Success

        val detalle = ObtenerDetallePedidoUseCase(repository)(creado.data.id, RolUsuario.CLIENTE)
        assertTrue(detalle is AppResult.Success)
        assertEquals(1, detalle.data.detalles.size)
        assertEquals(EstadoPedido.RECIBIDO, detalle.data.historial.single().estadoNuevo)
        assertEquals(1, repository.lecturasDetalle)
    }

    @Test
    fun detalle_de_pedido_inexistente_devuelve_not_found() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val result = ObtenerDetallePedidoUseCase(repository)("no-existe", RolUsuario.ADMIN)
        assertTrue(result is AppResult.Failure)
        assertTrue(result.error is AppError.NotFound)
    }

    @Test
    fun pedido_antiguo_sin_resumen_se_muestra_y_abre_su_detalle() = runTest {
        val antiguo = pedidoGuardado("antiguo-1", 1_000L, resumen = null)
        val repository = FakeOrderRepository(initialOrders = listOf(antiguo), operationDelayMillis = 0L)

        val lista = repository.observeOrdersForRole(RolUsuario.ADMIN).first() as AppResult.Success
        val ui = lista.data.single().toUiForRole(RolUsuario.ADMIN)
        assertNull(ui.resumenProductos)
        assertNull(ui.cantidadItems)
        assertTrue(ui.productos.isEmpty())
        assertEquals("S/ 18.00", ui.totalTexto)

        val holder = DetallePedidoStateHolder(ObtenerDetallePedidoUseCase(repository), scope = holderScope())
        holder.onEvent(DetallePedidoEvent.Abrir("antiguo-1", RolUsuario.ADMIN))
        assertEquals(UiState.Loading, holder.state.value.detalleState)
        advanceUntilIdle()

        val estado = holder.state.value.detalleState
        assertTrue(estado is UiState.Success)
        assertEquals(listOf("1 x Pollo 1/4"), estado.data.productos)
        assertEquals(1, estado.data.historialTextos.size)

        holder.onEvent(DetallePedidoEvent.Cerrar)
        assertNull(holder.state.value.pedidoId)
    }

    @Test
    fun detalle_con_error_permite_reintentar() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(pedidoGuardado("p-1", 1_000L)),
            operationDelayMillis = 0L,
            initialReadFailureMode = FakeFailureMode.NO_CONNECTION
        )
        val holder = DetallePedidoStateHolder(ObtenerDetallePedidoUseCase(repository), scope = holderScope())
        holder.onEvent(DetallePedidoEvent.Abrir("p-1", RolUsuario.RECEPCION))
        advanceUntilIdle()
        assertTrue(holder.state.value.detalleState is UiState.Error)

        repository.setReadFailureMode(FakeFailureMode.NONE)
        holder.onEvent(DetallePedidoEvent.Reintentar)
        advanceUntilIdle()
        assertTrue(holder.state.value.detalleState is UiState.Success)
    }

    // --- Paginacion admin ---

    @Test
    fun paginacion_admin_de_30_en_30_sin_repetir_ni_saltar() = runTest {
        val pedidos = (1..35).map { pedidoGuardado("pedido-" + it.toString().padStart(2, '0'), it * 1_000L) }
        val repository = FakeOrderRepository(initialOrders = pedidos.shuffled(), operationDelayMillis = 0L)
        val consultar = ConsultarPedidosAdminUseCase(repository)

        val primera = consultar(null) as AppResult.Success
        assertEquals(30, primera.data.pedidos.size)
        assertTrue(primera.data.hayMas)
        assertEquals("pedido-35", primera.data.pedidos.first().id)
        assertTrue(primera.data.pedidos.all { it.detalles.isEmpty() })

        val segunda = consultar(primera.data.cursor) as AppResult.Success
        assertEquals(5, segunda.data.pedidos.size)
        assertFalse(segunda.data.hayMas)

        val ids = (primera.data.pedidos + segunda.data.pedidos).map { it.id }
        assertEquals(pedidos.map { it.id }.reversed(), ids)
    }

    @Test
    fun paginacion_desempata_por_id_si_la_fecha_es_igual() = runTest {
        val pedidos = listOf("a", "b", "c", "d").map { pedidoGuardado(it, 5_000L) }
        val repository = FakeOrderRepository(initialOrders = pedidos, operationDelayMillis = 0L)

        val primera = repository.consultarPedidosAdmin(2, null) as AppResult.Success
        val segunda = repository.consultarPedidosAdmin(2, primera.data.cursor) as AppResult.Success
        assertEquals(listOf("d", "c"), primera.data.pedidos.map { it.id })
        assertEquals(listOf("b", "a"), segunda.data.pedidos.map { it.id })
    }

    @Test
    fun conteo_admin_cuenta_todos_los_pedidos_aunque_la_lista_pagine() = runTest {
        val pedidos = (1..35).map { i ->
            pedidoGuardado("p$i", i * 1_000L, estado = if (i <= 10) EstadoPedido.ENTREGADO else EstadoPedido.RECIBIDO)
        }
        val repository = FakeOrderRepository(initialOrders = pedidos, operationDelayMillis = 0L)

        val conteo = repository.contarPedidosAdmin() as AppResult.Success
        assertEquals(35, conteo.data.totalPedidos)
        assertEquals(10, conteo.data.cantidadPorEstado[EstadoPedido.ENTREGADO])
        assertEquals(25, conteo.data.cantidadPorEstado[EstadoPedido.RECIBIDO])
        assertEquals(10 * 1800L, conteo.data.ventasEntregadasCentimos)
    }

    @Test
    fun admin_carga_30_y_cargar_mas_agrega_el_resto() = runTest {
        val pedidos = (1..35).map { pedidoGuardado("p$it", it * 1_000L) }
        val orders = FakeOrderRepository(initialOrders = pedidos, operationDelayMillis = 0L)
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = AdministradorStateHolder(
            consultarResumen = ConsultarResumenAdministradorUseCase(products, orders),
            consultarPedidosAdmin = ConsultarPedidosAdminUseCase(orders),
            consultarProductos = ConsultarProductosAdminUseCase(products),
            guardarProducto = GuardarProductoUseCase(products),
            cambiarDisponibilidad = CambiarDisponibilidadProductoUseCase(products),
            eliminarProducto = EliminarProductoUseCase(products),
            scope = holderScope(),
            loadDelayMillis = 0L
        )

        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()
        val inicial = holder.state.value.summaryState
        assertTrue(inicial is UiState.Success)
        assertEquals(35, inicial.data.totalPedidos)
        assertEquals(30, inicial.data.ultimosPedidos.size)
        assertTrue(inicial.data.hayMasPedidos)
        assertEquals(5, inicial.data.ultimosCambios.size)

        holder.onEvent(AdministradorScreenEvent.CargarMasPedidos)
        advanceUntilIdle()
        val final = holder.state.value.summaryState
        assertTrue(final is UiState.Success)
        assertEquals(35, final.data.ultimosPedidos.size)
        assertEquals(35, final.data.ultimosPedidos.map { it.id }.toSet().size)
        assertFalse(final.data.hayMasPedidos)
        assertFalse(holder.state.value.cargandoMasPedidos)
        assertEquals(0, orders.lecturasDetalle)
    }

    // --- Helpers ---

    private fun detalle(id: String, nombre: String, cantidad: Int) = DetallePedido(
        productoId = id,
        nombreProducto = nombre,
        cantidad = cantidad,
        precioUnitarioCentimos = 1800L
    )

    private fun nuevoPedido(vararg detalles: DetallePedido) = Pedido(
        id = "",
        clienteId = "cliente-demo",
        direccionEntrega = "Av. Siempre Viva 123",
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = detalles.toList(),
        totalCentimos = detalles.sumOf { it.precioUnitarioCentimos * it.cantidad },
        estado = EstadoPedido.RECIBIDO
    )

    /** Pedido ya guardado. [resumen] null simula un pedido creado antes del M4. */
    private fun pedidoGuardado(
        id: String,
        fechaMillis: Long,
        estado: EstadoPedido = EstadoPedido.RECIBIDO,
        resumen: String? = "1x Pollo 1/4"
    ) = Pedido(
        id = id,
        clienteId = "cliente-demo",
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = listOf(detalle("pollo", "Pollo 1/4", 1)),
        totalCentimos = 1800L,
        estado = estado,
        historial = listOf(
            HistorialEstadoPedido(
                estadoAnterior = null,
                estadoNuevo = EstadoPedido.RECIBIDO,
                usuarioId = "cliente-demo",
                usuarioNombre = "Cliente Demo",
                rolVisual = "cliente",
                observacion = "Pedido registrado por el cliente"
            )
        ),
        fechaCreacionMillis = fechaMillis,
        resumenItems = resumen,
        cantidadItems = resumen?.let { 1 }
    )
}
