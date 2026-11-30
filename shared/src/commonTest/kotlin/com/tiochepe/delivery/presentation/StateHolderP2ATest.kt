package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerUsuarioActualIdUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.CambiarDisponibilidadProductoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarProductosAdminUseCase
import com.tiochepe.delivery.domain.usecase.EliminarProductoUseCase
import com.tiochepe.delivery.domain.usecase.GuardarProductoUseCase
import com.tiochepe.delivery.presentation.admin.AdministradorScreenEvent
import com.tiochepe.delivery.presentation.admin.AdministradorStateHolder
import com.tiochepe.delivery.presentation.app.AppScreenEffect
import com.tiochepe.delivery.presentation.app.AppScreenEvent
import com.tiochepe.delivery.presentation.app.AppStateHolder
import com.tiochepe.delivery.presentation.app.DemoModule
import com.tiochepe.delivery.presentation.client.ClienteSection
import com.tiochepe.delivery.presentation.client.ClienteScreenEffect
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEffect
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEvent
import com.tiochepe.delivery.presentation.cocina.CocinaStateHolder
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEffect
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEvent
import com.tiochepe.delivery.presentation.recepcion.RecepcionStateHolder
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEffect
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEvent
import com.tiochepe.delivery.presentation.repartidor.RepartidorStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class StateHolderP2ATest {
    @Test
    fun app_estado_inicial_es_selector() = runTest {
        val holder = AppStateHolder(scope = this)

        assertEquals(DemoModule.SELECTOR, holder.state.value.selectedModule)
    }

    @Test
    fun app_emite_efecto_de_navegacion() = runTest {
        val holder = AppStateHolder(scope = this)
        var navigation: DemoModule? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is AppScreenEffect.NavigateToModule -> navigation = effect.module
                }
            }
        }

        holder.onEvent(AppScreenEvent.SelectModule(DemoModule.CLIENTE))
        advanceUntilIdle()

        assertEquals(DemoModule.CLIENTE, holder.state.value.selectedModule)
        assertEquals(DemoModule.CLIENTE, navigation)
    }

    @Test
    fun cliente_estado_inicial_es_idle() = runTest {
        val holder = clienteHolder(scope = holderScope())

        assertTrue(holder.state.value.catalogState is UiState.Idle)
        assertTrue(holder.state.value.historyState is UiState.Idle)
        assertEquals(ClienteSection.CATALOGO, holder.state.value.selectedSection)
        assertTrue(holder.state.value.cartItems.isEmpty())
        assertNull(holder.state.value.catalogState.errorOrNull())
    }

    @Test
    fun cliente_expone_loading_mientras_carga() = runTest {
        val holder = clienteHolder(scope = holderScope(), loadDelayMillis = 1_000L)

        holder.onEvent(ClienteScreenEvent.Load)
        runCurrent()

        assertTrue(holder.state.value.catalogState is UiState.Loading)
        assertTrue(holder.state.value.historyState is UiState.Loading)
    }

    @Test
    fun cliente_carga_catalogo_exitoso() = runTest {
        val holder = clienteHolder(scope = holderScope())

        holder.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()

        val catalogState = holder.state.value.catalogState
        assertTrue(catalogState is UiState.Success)
        assertEquals(6, catalogState.data.size)
    }

    @Test
    fun cliente_muestra_catalogo_vacio() = runTest {
        val products = FakeProductRepository(initialProducts = emptyList(), operationDelayMillis = 0L)
        val holder = clienteHolder(scope = holderScope(), productRepository = products)

        holder.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()

        assertTrue(holder.state.value.catalogState is UiState.Empty)
    }

    @Test
    fun cliente_muestra_error_y_permita_reintento_de_catalogo() = runTest {
        val products = FakeProductRepository(
            initialFailureMode = FakeFailureMode.NO_CONNECTION,
            operationDelayMillis = 0L
        )
        val holder = clienteHolder(scope = holderScope(), productRepository = products)

        holder.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()

        val errorState = holder.state.value.catalogState
        assertTrue(errorState is UiState.Error)
        assertEquals(AppError.NoConnection, errorState.error)
        assertTrue(errorState.canRetry)

        products.setFailureMode(FakeFailureMode.NONE)
        holder.onEvent(ClienteScreenEvent.RetryCatalog)
        advanceUntilIdle()

        assertTrue(holder.state.value.catalogState is UiState.Success)
    }

    @Test
    fun cliente_emite_mensaje_al_agregar_producto() = runTest {
        val holder = clienteHolder(scope = holderScope())
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is ClienteScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()

        assertEquals("Producto agregado al carrito", message)
        assertEquals(1, holder.state.value.cartItems.size)
        assertEquals("S/ 15.00", holder.state.value.cartItems.first().precioUnitarioTexto)
        assertEquals(ClienteSection.CATALOGO, holder.state.value.selectedSection)
    }

    @Test
    fun cliente_contador_y_total_del_carrito_funcionan_en_catalogo() = runTest {
        val holder = clienteHolder(scope = holderScope())

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos[1].id))
        advanceUntilIdle()

        val cartCount = holder.state.value.cartItems.sumOf { item -> item.cantidad }
        assertEquals(2, cartCount)
        assertEquals("S/ 43.00", holder.state.value.subtotalTexto)
        assertEquals("S/ 3.00", holder.state.value.deliveryTexto)
        assertEquals("S/ 46.00", holder.state.value.totalTexto)
        assertEquals(ClienteSection.CATALOGO, holder.state.value.selectedSection)
    }

    @Test
    fun cliente_producto_agotado_emite_error_visible() = runTest {
        val agotado = FakeData.productos.first().copy(disponible = false)
        val products = FakeProductRepository(initialProducts = listOf(agotado), operationDelayMillis = 0L)
        val holder = clienteHolder(scope = holderScope(), productRepository = products)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is ClienteScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(ClienteScreenEvent.AddProduct(agotado.id))
        advanceUntilIdle()

        assertEquals(AppError.ProductUnavailable.toUserMessage(), message)
        assertTrue(holder.state.value.cartItems.isEmpty())
    }

    @Test
    fun cliente_evitar_doble_confirmacion_de_pedido() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val holder = clienteHolder(scope = holderScope(), orderRepository = orders, loadDelayMillis = 1_000L)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { }
        }

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Av. Demo 123"))
        holder.onEvent(ClienteScreenEvent.ConfirmOrder)
        runCurrent()
        holder.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        assertEquals(1, orders.currentOrders().size)
    }

    @Test
    fun cliente_carrito_vacio_no_crea_pedido() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val holder = clienteHolder(scope = holderScope(), orderRepository = orders)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is ClienteScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        assertEquals("Agrega al menos un producto al carrito.", message)
        assertTrue(orders.currentOrders().isEmpty())
    }

    @Test
    fun cliente_direccion_vacia_no_crea_pedido() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val holder = clienteHolder(scope = holderScope(), orderRepository = orders)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is ClienteScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        assertEquals("Ingresa la direcci\u00F3n de entrega.", message)
        assertEquals("Ingresa la direcci\u00F3n de entrega.", holder.state.value.direccionError)
        assertTrue(orders.currentOrders().isEmpty())
    }

    @Test
    fun cliente_pedido_correcto_limpia_carrito_y_formulario() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val holder = clienteHolder(scope = holderScope(), orderRepository = orders)

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Jr. Las Brasas 456"))
        holder.onEvent(ClienteScreenEvent.DeliveryReferenceChanged("Puerta azul"))
        holder.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        assertEquals(1, orders.currentOrders().size)
        assertTrue(holder.state.value.cartItems.isEmpty())
        assertEquals("", holder.state.value.direccionEntrega)
        assertEquals("", holder.state.value.referenciaEntrega)
        assertNull(holder.state.value.direccionError)
        assertEquals(ClienteSection.SEGUIMIENTO, holder.state.value.selectedSection)
    }

    @Test
    fun recepcion_muestra_lista_vacia() = runTest {
        val holder = recepcionHolder(scope = holderScope())

        holder.onEvent(RecepcionScreenEvent.Load)
        advanceUntilIdle()

        assertTrue(holder.state.value.ordersState is UiState.Empty)
    }

    @Test
    fun cocina_muestra_lista_vacia() = runTest {
        val holder = cocinaHolder(scope = holderScope())

        holder.onEvent(CocinaScreenEvent.Load)
        advanceUntilIdle()

        assertTrue(holder.state.value.ordersState is UiState.Empty)
    }

    @Test
    fun repartidor_muestra_lista_vacia() = runTest {
        val holder = repartidorHolder(scope = holderScope())

        holder.onEvent(RepartidorScreenEvent.Load)
        advanceUntilIdle()

        assertTrue(holder.state.value.ordersState is UiState.Empty)
    }

    @Test
    fun administrador_sin_pedidos_muestra_resumen_vacio() = runTest {
        val holder = administradorHolder(scope = this)

        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        assertTrue(holder.state.value.summaryState is UiState.Empty)
    }

    @Test
    fun recepcion_muestra_permiso_denegado_sin_reintento() = runTest {
        val orders = FakeOrderRepository(
            operationDelayMillis = 0L,
            initialReadFailureMode = FakeFailureMode.PERMISSION_DENIED
        )
        val holder = recepcionHolder(scope = holderScope(), orderRepository = orders)

        holder.onEvent(RecepcionScreenEvent.Load)
        advanceUntilIdle()

        val ordersState = holder.state.value.ordersState
        assertTrue(ordersState is UiState.Error)
        assertEquals(AppError.PermissionDenied, ordersState.error)
        assertTrue(!ordersState.canRetry)
    }

    @Test
    fun recepcion_reintenta_lectura_segura() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = listOf(testOrder("pedido-test", EstadoPedido.RECIBIDO, total = 1800L)),
            operationDelayMillis = 0L,
            initialReadFailureMode = FakeFailureMode.NO_CONNECTION
        )
        val holder = recepcionHolder(scope = holderScope(), orderRepository = orders)

        holder.onEvent(RecepcionScreenEvent.Load)
        advanceUntilIdle()
        assertTrue(holder.state.value.ordersState is UiState.Error)

        orders.setReadFailureMode(FakeFailureMode.NONE)
        holder.onEvent(RecepcionScreenEvent.Retry)
        advanceUntilIdle()

        val ordersState = holder.state.value.ordersState
        assertTrue(ordersState is UiState.Success)
        assertEquals(1, ordersState.data.size)
    }

    @Test
    fun recepcion_transicion_valida_confirma_pedido() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = listOf(testOrder("pedido-test", EstadoPedido.RECIBIDO, total = 1800L)),
            operationDelayMillis = 0L
        )
        val holder = recepcionHolder(scope = holderScope(), orderRepository = orders)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is RecepcionScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(RecepcionScreenEvent.Confirmar("pedido-test"))
        advanceUntilIdle()

        assertEquals(EstadoPedido.CONFIRMADO, orders.currentOrders().first().estado)
        assertEquals("Estado actualizado correctamente.", message)
    }

    @Test
    fun error_de_repositorio_muestra_mensaje_controlado() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = listOf(testOrder("pedido-test", EstadoPedido.RECIBIDO, total = 1800L)),
            operationDelayMillis = 0L,
            initialWriteFailureMode = FakeFailureMode.NO_CONNECTION
        )
        val holder = recepcionHolder(scope = holderScope(), orderRepository = orders)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is RecepcionScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(RecepcionScreenEvent.Confirmar("pedido-test"))
        advanceUntilIdle()

        assertEquals(AppError.NoConnection.toUserMessage(), message)
        assertEquals(EstadoPedido.RECIBIDO, orders.currentOrders().first().estado)
    }

    @Test
    fun error_de_permisos_muestra_mensaje_amigable() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = listOf(testOrder("pedido-test", EstadoPedido.RECIBIDO, total = 1800L)),
            operationDelayMillis = 0L,
            initialWriteFailureMode = FakeFailureMode.PERMISSION_DENIED
        )
        val holder = recepcionHolder(scope = holderScope(), orderRepository = orders)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is RecepcionScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(RecepcionScreenEvent.Confirmar("pedido-test"))
        advanceUntilIdle()

        assertEquals(AppError.PermissionDenied.toUserMessage(), message)
        assertEquals(EstadoPedido.RECIBIDO, orders.currentOrders().first().estado)
    }

    @Test
    fun cocina_transicion_invalida_emite_mensaje() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = listOf(testOrder("pedido-test", EstadoPedido.RECIBIDO, total = 1800L)),
            operationDelayMillis = 0L
        )
        val holder = cocinaHolder(scope = holderScope(), orderRepository = orders)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is CocinaScreenEffect.ShowMessage -> message = effect.message
                }
            }
        }

        holder.onEvent(CocinaScreenEvent.MarcarEnPreparacion("pedido-test"))
        advanceUntilIdle()

        assertEquals(EstadoPedido.RECIBIDO, orders.currentOrders().first().estado)
        assertEquals(AppError.InvalidTransition.toUserMessage(), message)
    }

    @Test
    fun administrador_muestra_timeout_recuperable() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val orders = FakeOrderRepository(
            operationDelayMillis = 0L,
            initialReadFailureMode = FakeFailureMode.TIMEOUT
        )
        val holder = administradorHolder(scope = this, productRepository = products, orderRepository = orders)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { }
        }

        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        val summaryState = holder.state.value.summaryState
        assertTrue(summaryState is UiState.Error)
        assertEquals(AppError.Timeout, summaryState.error)
        assertTrue(summaryState.canRetry)
    }

    @Test
    fun administrador_muestra_resumen_exitoso() = runTest {
        val orders = FakeOrderRepository(
            initialOrders = listOf(
                testOrder("pedido-entregado", EstadoPedido.ENTREGADO, total = 1800L),
                testOrder("pedido-confirmado", EstadoPedido.CONFIRMADO, total = 5000L)
            ),
            operationDelayMillis = 0L
        )
        val holder = administradorHolder(scope = this, orderRepository = orders)

        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        val summaryState = holder.state.value.summaryState
        assertTrue(summaryState is UiState.Success)
        assertEquals(2, summaryState.data.totalPedidos)
        assertEquals("S/ 18.00", summaryState.data.ventasEntregadasTexto)
        assertEquals(6, summaryState.data.productosDisponibles.size)
    }

    private fun clienteHolder(
        scope: CoroutineScope,
        productRepository: FakeProductRepository = FakeProductRepository(operationDelayMillis = 0L),
        orderRepository: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L),
        loadDelayMillis: Long = 0L
    ): ClienteStateHolder {
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(productRepository),
            agregarProducto = AgregarProductoUseCase(productRepository),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orderRepository),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orderRepository),
            scope = scope,
            loadDelayMillis = loadDelayMillis,
            // Sesion del cliente demo (cliente@demo.local).
            obtenerUsuarioActualId = ObtenerUsuarioActualIdUseCase(FakeAuthRepository(initialUserId = "cliente-demo"))
        )
    }

    private fun recepcionHolder(
        scope: CoroutineScope,
        orderRepository: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L),
        loadDelayMillis: Long = 0L
    ): RecepcionStateHolder {
        return RecepcionStateHolder(
            consultarPedidos = ConsultarPedidosRecepcionUseCase(orderRepository),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(orderRepository),
            scope = scope,
            loadDelayMillis = loadDelayMillis
        )
    }

    private fun cocinaHolder(
        scope: CoroutineScope,
        orderRepository: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L),
        loadDelayMillis: Long = 0L
    ): CocinaStateHolder {
        return CocinaStateHolder(
            consultarPedidos = ConsultarPedidosPorRolUseCase(orderRepository),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(orderRepository),
            scope = scope,
            loadDelayMillis = loadDelayMillis
        )
    }

    private fun repartidorHolder(
        scope: CoroutineScope,
        orderRepository: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L),
        loadDelayMillis: Long = 0L
    ): RepartidorStateHolder {
        return RepartidorStateHolder(
            consultarPedidos = ConsultarPedidosPorRolUseCase(orderRepository),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(orderRepository),
            scope = scope,
            loadDelayMillis = loadDelayMillis
        )
    }

    private fun administradorHolder(
        scope: CoroutineScope,
        productRepository: FakeProductRepository = FakeProductRepository(operationDelayMillis = 0L),
        orderRepository: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L),
        loadDelayMillis: Long = 0L
    ): AdministradorStateHolder {
        return AdministradorStateHolder(
            consultarResumen = ConsultarResumenAdministradorUseCase(productRepository, orderRepository),
            consultarPedidosAdmin = ConsultarPedidosAdminUseCase(orderRepository),
            consultarProductos = ConsultarProductosAdminUseCase(productRepository),
            guardarProducto = GuardarProductoUseCase(productRepository),
            cambiarDisponibilidad = CambiarDisponibilidadProductoUseCase(productRepository),
            eliminarProducto = EliminarProductoUseCase(productRepository),
            scope = scope,
            loadDelayMillis = loadDelayMillis
        )
    }

    private fun UiState<*>.errorOrNull(): AppError? = (this as? UiState.Error)?.error

    private fun testOrder(id: String, status: EstadoPedido, total: Long): Pedido {
        return Pedido(
            id = id,
            clienteId = "cliente-demo",
            telefonoEntrega = "999888777",
            direccionEntrega = "Dirección demo",
            referenciaEntrega = "Referencia demo",
            metodoPago = MetodoPagoPedido.EFECTIVO,
            observaciones = "Demo",
            detalles = listOf(
                DetallePedido(
                    productoId = FakeData.productos.first().id,
                    nombreProducto = FakeData.productos.first().nombre,
                    cantidad = 1,
                    precioUnitarioCentimos = FakeData.productos.first().precioCentimos
                )
            ),
            totalCentimos = total,
            estado = status,
            repartidorId = "repartidor-demo",
            solicitudId = id
        )
    }
}
