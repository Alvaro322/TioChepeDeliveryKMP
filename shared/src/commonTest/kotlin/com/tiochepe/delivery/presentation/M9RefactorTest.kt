package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.moduloActivo
import com.tiochepe.delivery.presentation.app.DemoModule
import com.tiochepe.delivery.presentation.common.BandejaPedidosStateHolder
import com.tiochepe.delivery.presentation.common.EstadoBandejaPedidos
import com.tiochepe.delivery.presentation.common.PedidoUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** M9: comportamiento comun de BandejaPedidosStateHolder y del router de App. */
@OptIn(ExperimentalCoroutinesApi::class)
class M9RefactorTest {

    private data class EstadoPrueba(
        override val ordersState: UiState<List<PedidoUi>> = UiState.Idle,
        override val isBusy: Boolean = false
    ) : EstadoBandejaPedidos

    /** Bandeja minima: los pedidos llegan por el flujo que entregue la prueba. */
    private class BandejaPrueba(
        private val fuente: () -> Flow<AppResult<List<Pedido>>>,
        cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
        scope: CoroutineScope
    ) : BandejaPedidosStateHolder<EstadoPrueba, String>(
        rol = RolUsuario.RECEPCION,
        estadoInicial = { EstadoPrueba() },
        cambiarEstadoPedido = cambiarEstadoPedido,
        scope = scope,
        loadDelayMillis = 0L
    ) {
        var escuchas = 0

        fun confirmar(orderId: String) = changeStatus(orderId, EstadoPedido.CONFIRMADO)

        override fun observarPedidos(): Flow<AppResult<List<Pedido>>> {
            escuchas++
            return fuente()
        }

        override fun EstadoPrueba.copiar(ordersState: UiState<List<PedidoUi>>, isBusy: Boolean) =
            copy(ordersState = ordersState, isBusy = isBusy)

        override fun crearMensaje(message: String): String = message
    }

    private fun repositorio() = FakeOrderRepository(
        initialOrders = listOf(order("p1", EstadoPedido.RECIBIDO)),
        operationDelayMillis = 0L
    )

    @Test
    fun ignora_cambio_de_estado_mientras_espera_la_primera_carga() = runTest {
        val pedidos = MutableSharedFlow<AppResult<List<Pedido>>>()
        val bandeja = BandejaPrueba({ pedidos }, CambiarEstadoPedidoUseCase(repositorio()), holderScope())
        val mensajes = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { bandeja.effects.collect { mensajes += it } }

        bandeja.load()
        advanceUntilIdle()
        assertTrue(bandeja.state.value.isBusy)
        bandeja.confirmar("p1")
        advanceUntilIdle()
        assertTrue(mensajes.isEmpty(), "No debe cambiar estado mientras la bandeja esta ocupada")

        pedidos.emit(AppResult.Success(listOf(order("p1", EstadoPedido.RECIBIDO))))
        advanceUntilIdle()
        assertFalse(bandeja.state.value.isBusy)
        assertIs<UiState.Success<List<PedidoUi>>>(bandeja.state.value.ordersState)
    }

    @Test
    fun clear_private_state_reinicia_estado_y_cancela_la_escucha() = runTest {
        val pedidos = MutableSharedFlow<AppResult<List<Pedido>>>()
        val bandeja = BandejaPrueba({ pedidos }, CambiarEstadoPedidoUseCase(repositorio()), holderScope())

        bandeja.load()
        advanceUntilIdle()
        pedidos.emit(AppResult.Success(listOf(order("p1", EstadoPedido.RECIBIDO))))
        advanceUntilIdle()
        bandeja.clearPrivateState()
        advanceUntilIdle()

        assertEquals(EstadoPrueba(), bandeja.state.value)
        assertEquals(0, pedidos.subscriptionCount.value, "La escucha debe cancelarse al cerrar sesion")
    }

    @Test
    fun cambio_de_estado_reabre_la_escucha_si_se_cerro_por_error() = runTest {
        val bandeja = BandejaPrueba(
            fuente = {
                flow {
                    emit(AppResult.Success(listOf(order("p1", EstadoPedido.RECIBIDO))))
                    error("escucha cerrada")
                }
            },
            cambiarEstadoPedido = CambiarEstadoPedidoUseCase(repositorio()),
            scope = holderScope()
        )
        val mensajes = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { bandeja.effects.collect { mensajes += it } }

        bandeja.load()
        advanceUntilIdle()
        assertIs<UiState.Error>(bandeja.state.value.ordersState)
        assertEquals(1, bandeja.escuchas)

        bandeja.confirmar("p1")
        advanceUntilIdle()

        assertTrue("Estado actualizado correctamente." in mensajes)
        assertEquals(2, bandeja.escuchas, "Tras el cambio debe volver a escuchar la bandeja")
        assertFalse(bandeja.state.value.isBusy)
    }

    @Test
    fun modulo_activo_usa_el_rol_si_no_hay_modulo_elegido() {
        val session = AuthSession("u1", "Ana", "ana@demo.local", null, RolUsuario.COCINA)

        assertEquals(DemoModule.COCINA, moduloActivo(DemoModule.SELECTOR, session))
        assertEquals(DemoModule.RECEPCION, moduloActivo(DemoModule.RECEPCION, session))
    }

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
