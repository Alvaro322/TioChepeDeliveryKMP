package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.presentation.client.ClienteScreenEffect
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.common.toUiForRole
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class P11FinalIntegrationTest {
    @Test
    fun cliente_solo_ve_sus_pedidos() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(
                order("mio", EstadoPedido.RECIBIDO, clienteId = "cliente-demo"),
                order("ajeno", EstadoPedido.RECIBIDO, clienteId = "otro-cliente")
            ),
            operationDelayMillis = 0L
        )

        val result = repository.observeMyOrders().first()

        assertTrue(result is com.tiochepe.delivery.core.AppResult.Success)
        assertEquals(listOf("mio"), result.data.map { it.id })
    }

    @Test
    fun cocina_no_ve_datos_privados_y_repartidor_asignado_si_ve_entrega() {
        val pedido = order("privacidad", EstadoPedido.CONFIRMADO)

        val cocina = pedido.toUiForRole(RolUsuario.COCINA)
        val repartidor = pedido.copy(estado = EstadoPedido.EN_CAMINO).toUiForRole(RolUsuario.REPARTIDOR)

        assertNull(cocina.telefonoEntrega)
        assertNull(cocina.direccionEntrega)
        assertNull(cocina.referenciaEntrega)
        assertEquals("999888777", repartidor.telefonoEntrega)
        assertEquals("Jr. Las Brasas 456", repartidor.direccionEntrega)
        assertEquals("Puerta azul", repartidor.referenciaEntrega)
    }

    @Test
    fun cambio_de_cuenta_limpia_estado_visible_cliente() = runTest {
        val holder = clienteHolder(holderScope())

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Jr. Las Brasas 456"))
        holder.onEvent(ClienteScreenEvent.OrderObservationChanged("sin aji"))
        holder.clearPrivateState()

        assertTrue(holder.state.value.cartItems.isEmpty())
        assertEquals("", holder.state.value.direccionEntrega)
        assertEquals("", holder.state.value.observacionCliente)
        assertTrue(holder.state.value.historyState is UiState.Idle)
    }

    @Test
    fun metodo_observacion_repartidor_e_historial_se_mantienen_en_ui() {
        val pedido = order(
            id = "persistencia",
            status = EstadoPedido.EN_CAMINO,
            observacion = "llamar al llegar",
            repartidorId = "rep-1",
            repartidorNombre = "Rosa Reparto",
            history = true
        )

        val ui = pedido.toUiForRole(RolUsuario.ADMIN)

        assertEquals("Yape", ui.metodoPago)
        assertEquals("llamar al llegar", ui.observacionCliente)
        assertEquals("Rosa Reparto", ui.repartidorNombre)
        assertTrue(ui.historialTextos.isNotEmpty())
    }

    @Test
    fun empty_state_y_error_amigable_siguen_funcionando() = runTest {
        val repository = FakeOrderRepository(
            operationDelayMillis = 0L,
            initialReadFailureMode = FakeFailureMode.NO_CONNECTION
        )
        val holder = recepcionHolder(holderScope(), repository)

        holder.onEvent(RecepcionScreenEvent.Load)
        advanceUntilIdle()

        val state = holder.state.value.ordersState
        assertTrue(state is UiState.Error)
        assertEquals(AppError.NoConnection, state.error)

        repository.setReadFailureMode(FakeFailureMode.NONE)
        holder.onEvent(RecepcionScreenEvent.Retry)
        advanceUntilIdle()

        assertTrue(holder.state.value.ordersState is UiState.Empty)
    }

    @Test
    fun cliente_recibe_aviso_in_app_al_cambiar_estado_despues_de_refrescar() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("pedido", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )
        val holder = clienteHolder(holderScope(), repository)
        val messages = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is ClienteScreenEffect.ShowMessage) messages += effect.message
            }
        }

        holder.onEvent(ClienteScreenEvent.RetryHistory)
        advanceUntilIdle()
        repository.replaceOrders(listOf(order("pedido", EstadoPedido.EN_CAMINO)))
        holder.onEvent(ClienteScreenEvent.RetryHistory)
        advanceUntilIdle()

        assertTrue(messages.contains("Tu pedido cambio a: en camino."))
    }

    @Test
    fun recepcion_cocina_y_repartidor_emiten_avisos_in_app_sin_push() = runTest {
        val receptionRepository = FakeOrderRepository(operationDelayMillis = 0L)
        val kitchenRepository = FakeOrderRepository(operationDelayMillis = 0L)
        val deliveryRepository = FakeOrderRepository(operationDelayMillis = 0L)
        val recepcion = recepcionHolder(holderScope(), receptionRepository)
        val cocina = cocinaHolder(holderScope(), kitchenRepository)
        val repartidor = repartidorHolder(holderScope(), deliveryRepository)
        val messages = mutableListOf<String>()

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            recepcion.effects.collect { effect ->
                if (effect is RecepcionScreenEffect.ShowMessage) messages += effect.message
            }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            cocina.effects.collect { effect ->
                if (effect is CocinaScreenEffect.ShowMessage) messages += effect.message
            }
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            repartidor.effects.collect { effect ->
                if (effect is RepartidorScreenEffect.ShowMessage) messages += effect.message
            }
        }

        recepcion.onEvent(RecepcionScreenEvent.Load)
        cocina.onEvent(CocinaScreenEvent.Load)
        repartidor.onEvent(RepartidorScreenEvent.Load)
        advanceUntilIdle()

        receptionRepository.replaceOrders(listOf(order("recibido", EstadoPedido.RECIBIDO)))
        kitchenRepository.replaceOrders(listOf(order("confirmado", EstadoPedido.CONFIRMADO)))
        deliveryRepository.replaceOrders(listOf(order("listo", EstadoPedido.LISTO_ENTREGA)))

        recepcion.onEvent(RecepcionScreenEvent.Retry)
        cocina.onEvent(CocinaScreenEvent.Retry)
        repartidor.onEvent(RepartidorScreenEvent.Retry)
        advanceUntilIdle()

        assertTrue(messages.contains("Nuevo pedido recibido."))
        assertTrue(messages.contains("Nuevo pedido confirmado."))
        assertTrue(messages.contains("Pedido listo para entrega."))
    }

    private fun clienteHolder(
        scope: CoroutineScope,
        orderRepository: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L)
    ): ClienteStateHolder {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orderRepository),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orderRepository),
            scope = scope,
            loadDelayMillis = 0L
        )
    }

    private fun recepcionHolder(scope: CoroutineScope, repository: FakeOrderRepository): RecepcionStateHolder {
        return RecepcionStateHolder(
            consultarPedidos = ConsultarPedidosRecepcionUseCase(repository),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repository),
            scope = scope,
            loadDelayMillis = 0L
        )
    }

    private fun cocinaHolder(scope: CoroutineScope, repository: FakeOrderRepository): CocinaStateHolder {
        return CocinaStateHolder(
            consultarPedidos = ConsultarPedidosPorRolUseCase(repository),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repository),
            scope = scope,
            loadDelayMillis = 0L
        )
    }

    private fun repartidorHolder(scope: CoroutineScope, repository: FakeOrderRepository): RepartidorStateHolder {
        return RepartidorStateHolder(
            consultarPedidos = ConsultarPedidosPorRolUseCase(repository),
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repository),
            scope = scope,
            loadDelayMillis = 0L
        )
    }

    private fun order(
        id: String,
        status: EstadoPedido,
        clienteId: String = "cliente-demo",
        observacion: String = "",
        repartidorId: String? = null,
        repartidorNombre: String? = null,
        history: Boolean = false
    ): Pedido {
        val cambio = if (history) {
            com.tiochepe.delivery.domain.model.HistorialEstadoPedido(
                estadoAnterior = EstadoPedido.LISTO_ENTREGA,
                estadoNuevo = status,
                usuarioId = repartidorId.orEmpty(),
                usuarioNombre = repartidorNombre.orEmpty(),
                rolVisual = "repartidor",
                observacion = "Pedido tomado por el repartidor"
            )
        } else {
            null
        }
        return Pedido(
            id = id,
            clienteId = clienteId,
            telefonoEntrega = "999888777",
            direccionEntrega = "Jr. Las Brasas 456",
            referenciaEntrega = "Puerta azul",
            metodoPago = MetodoPagoPedido.YAPE,
            observaciones = "Pedido regular",
            observacionCliente = observacion,
            detalles = listOf(
                DetallePedido(
                    productoId = FakeData.productos.first().id,
                    nombreProducto = FakeData.productos.first().nombre,
                    cantidad = 1,
                    precioUnitarioCentimos = FakeData.productos.first().precioCentimos
                )
            ),
            totalCentimos = 1800L,
            estado = status,
            repartidorId = repartidorId,
            repartidorNombre = repartidorNombre,
            historial = cambio?.let { listOf(it) }.orEmpty(),
            ultimoCambio = cambio,
            solicitudId = id
        )
    }
}
