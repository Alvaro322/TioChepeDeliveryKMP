package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerUsuarioActualIdUseCase
import com.tiochepe.delivery.presentation.client.ClienteScreenEffect
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Cierre final: el cliente crea y ve sus pedidos con el uid de la sesion, no con "cliente-demo". */
@OptIn(ExperimentalCoroutinesApi::class)
class CierreFinalClienteIdTest {

    private fun TestScope.holder(auth: FakeAuthRepository, orders: FakeOrderRepository): ClienteStateHolder {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orders),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orders),
            scope = holderScope(),
            loadDelayMillis = 0L,
            obtenerUsuarioActualId = ObtenerUsuarioActualIdUseCase(auth)
        )
    }

    private fun TestScope.confirmarPedido(holder: ClienteStateHolder): () -> String? {
        var mensaje: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                when (effect) {
                    is ClienteScreenEffect.ShowMessage -> mensaje = effect.message
                }
            }
        }
        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Jr. Grau 120, Pampas"))
        holder.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()
        return { mensaje }
    }

    @Test
    fun pedido_se_crea_con_el_uid_de_la_sesion() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-nuevo-42", operationDelayMillis = 0L)
        val orders = FakeOrderRepository(operationDelayMillis = 0L, clienteActualId = { auth.currentUserId.value })

        confirmarPedido(holder(auth, orders))

        val creado = orders.currentOrders().single()
        assertEquals("cliente-nuevo-42", creado.clienteId)
        assertEquals("cliente-nuevo-42", creado.historial.first().usuarioId)
        val mios = orders.observeMyOrders().first()
        assertTrue(mios is AppResult.Success && mios.data.map { it.id } == listOf(creado.id))
    }

    @Test
    fun sin_sesion_no_se_crea_el_pedido() = runTest {
        val auth = FakeAuthRepository(initialUserId = null, operationDelayMillis = 0L)
        val orders = FakeOrderRepository(operationDelayMillis = 0L, clienteActualId = { auth.currentUserId.value })

        val mensaje = confirmarPedido(holder(auth, orders))

        assertTrue(orders.currentOrders().isEmpty())
        assertEquals(AppError.SessionExpired.toUserMessage(), mensaje())
    }

    @Test
    fun fake_rechaza_pedido_a_nombre_de_otro_cliente_como_las_reglas() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L, clienteActualId = { "cliente-a" })
        val ajeno = Pedido(
            id = "",
            clienteId = "cliente-b",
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
            totalCentimos = FakeData.productos.first().precioCentimos,
            estado = EstadoPedido.RECIBIDO,
            direccionEntrega = "Jr. Grau 120, Pampas"
        )

        assertEquals(AppResult.Failure(AppError.PermissionDenied), orders.createOrder(ajeno))
        assertTrue(orders.currentOrders().isEmpty())
    }

    @Test
    fun cada_cliente_fake_ve_solo_sus_pedidos() = runTest {
        var uid: String? = "cliente-a"
        val orders = FakeOrderRepository(operationDelayMillis = 0L, clienteActualId = { uid })
        val auth = FakeAuthRepository(initialUserId = "cliente-a", operationDelayMillis = 0L)
        confirmarPedido(holder(auth, orders))

        uid = "cliente-b"
        val deB = orders.observeMyOrders().first()
        assertTrue(deB is AppResult.Success && deB.data.isEmpty())
        uid = null
        val sinSesion = orders.observeMyOrders().first()
        assertTrue(sinSesion is AppResult.Success && sinSesion.data.isEmpty())
        assertNull(orders.currentOrders().firstOrNull { it.clienteId != "cliente-a" })
    }
}
