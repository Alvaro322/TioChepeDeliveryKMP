package com.tiochepe.delivery.presentation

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
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.presentation.client.ClienteScreenEffect
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEffect
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEvent
import com.tiochepe.delivery.presentation.cocina.CocinaStateHolder
import com.tiochepe.delivery.presentation.common.PedidoUi
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEvent
import com.tiochepe.delivery.presentation.recepcion.RecepcionStateHolder
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEvent
import com.tiochepe.delivery.presentation.repartidor.RepartidorStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * M1: las bandejas escuchan el repositorio en tiempo real.
 * Ninguna prueba vuelve a enviar Load/Retry despues de la carga inicial.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class P12TiempoRealTest {
    @Test
    fun cambio_de_estado_aparece_en_las_bandejas_sin_refrescar() = runTest {
        // Un solo repositorio compartido simula Firestore visto desde varios dispositivos.
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("p1", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )
        val recepcion = recepcionHolder(holderScope(), repository)
        val cocina = cocinaHolder(holderScope(), repository)
        val repartidor = repartidorHolder(holderScope(), repository)
        val kitchenMessages = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            cocina.effects.collect { effect ->
                if (effect is CocinaScreenEffect.ShowMessage) kitchenMessages += effect.message
            }
        }

        recepcion.onEvent(RecepcionScreenEvent.Load)
        cocina.onEvent(CocinaScreenEvent.Load)
        repartidor.onEvent(RepartidorScreenEvent.Load)
        advanceUntilIdle()
        assertEquals(listOf("p1"), recepcion.state.value.ordersState.orderIds())
        assertEquals(emptyList(), cocina.state.value.ordersState.orderIds())

        // Recepcion confirma desde "otro dispositivo": nadie pulsa refrescar.
        repository.changeStatus("p1", EstadoPedido.CONFIRMADO)
        advanceUntilIdle()

        assertEquals(emptyList(), recepcion.state.value.ordersState.orderIds())
        assertEquals(listOf("p1"), cocina.state.value.ordersState.orderIds())
        assertTrue(kitchenMessages.contains("Nuevo pedido confirmado."))

        // La cocina avanza el pedido y la bandeja del repartidor lo recibe sola.
        repository.changeStatus("p1", EstadoPedido.EN_PREPARACION)
        repository.changeStatus("p1", EstadoPedido.LISTO_ENTREGA)
        advanceUntilIdle()

        assertEquals(emptyList(), cocina.state.value.ordersState.orderIds())
        assertEquals(listOf("p1"), repartidor.state.value.ordersState.orderIds())
    }

    @Test
    fun mis_pedidos_del_cliente_avisa_cambio_de_estado_sin_refrescar() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("p1", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )
        val cliente = clienteHolder(holderScope(), repository)
        val messages = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            cliente.effects.collect { effect ->
                if (effect is ClienteScreenEffect.ShowMessage) messages += effect.message
            }
        }

        cliente.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()

        repository.changeStatus("p1", EstadoPedido.CONFIRMADO)
        advanceUntilIdle()

        val history = cliente.state.value.historyState
        assertTrue(history is UiState.Success)
        assertEquals(EstadoPedido.CONFIRMADO, history.data.single().estado)
        assertTrue(messages.any { message -> message.startsWith("Tu pedido cambio a:") })
    }

    @Test
    fun al_limpiar_estado_se_deja_de_escuchar() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("p1", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )
        val recepcion = recepcionHolder(holderScope(), repository)

        recepcion.onEvent(RecepcionScreenEvent.Load)
        advanceUntilIdle()
        recepcion.clearPrivateState()
        repository.replaceOrders(listOf(order("p2", EstadoPedido.RECIBIDO)))
        advanceUntilIdle()

        // Tras cerrar sesion no deben llegar datos nuevos a la pantalla.
        assertEquals(UiState.Idle, recepcion.state.value.ordersState)
    }

    private fun UiState<List<PedidoUi>>.orderIds(): List<String> = when (this) {
        is UiState.Success -> data.map { order -> order.id }
        UiState.Empty -> emptyList()
        else -> error("Estado inesperado: $this")
    }

    private fun clienteHolder(scope: CoroutineScope, repository: FakeOrderRepository): ClienteStateHolder {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(repository),
            consultarPedidos = ConsultarPedidosPorRolUseCase(repository),
            scope = scope,
            loadDelayMillis = 0L
        )
    }

    private fun recepcionHolder(scope: CoroutineScope, repository: FakeOrderRepository) = RecepcionStateHolder(
        consultarPedidos = ConsultarPedidosRecepcionUseCase(repository),
        cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repository),
        scope = scope,
        loadDelayMillis = 0L
    )

    private fun cocinaHolder(scope: CoroutineScope, repository: FakeOrderRepository) = CocinaStateHolder(
        consultarPedidos = ConsultarPedidosPorRolUseCase(repository),
        cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repository),
        scope = scope,
        loadDelayMillis = 0L
    )

    private fun repartidorHolder(scope: CoroutineScope, repository: FakeOrderRepository) = RepartidorStateHolder(
        consultarPedidos = ConsultarPedidosPorRolUseCase(repository),
        cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repository),
        scope = scope,
        loadDelayMillis = 0L
    )

    private fun order(id: String, status: EstadoPedido) = Pedido(
        id = id,
        clienteId = "cliente-demo",
        telefonoEntrega = "999888777",
        direccionEntrega = "Jr. Las Brasas 456",
        referenciaEntrega = "Puerta azul",
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = listOf(
            DetallePedido(
                productoId = "pollo-1-4",
                nombreProducto = "1/4 de pollo",
                cantidad = 1,
                precioUnitarioCentimos = 1800L
            )
        ),
        totalCentimos = 2300L,
        estado = status
    )
}
