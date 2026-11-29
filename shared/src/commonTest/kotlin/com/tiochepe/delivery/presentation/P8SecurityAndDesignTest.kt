package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.data.fake.FakeData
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
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEvent
import com.tiochepe.delivery.presentation.cocina.CocinaStateHolder
import com.tiochepe.delivery.presentation.common.canViewDeliveryData
import com.tiochepe.delivery.presentation.common.toUiForRole
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEvent
import com.tiochepe.delivery.presentation.recepcion.RecepcionStateHolder
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEvent
import com.tiochepe.delivery.presentation.repartidor.RepartidorStateHolder
import com.tiochepe.delivery.presentation.screen.LogoPlacement
import com.tiochepe.delivery.presentation.screen.TioChepeLogoSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class P8SecurityAndDesignTest {
    @Test
    fun cliente_solo_recibe_sus_pedidos() = runTest {
        val own = secureOrder("propio", EstadoPedido.RECIBIDO, clienteId = "cliente-demo")
        val other = secureOrder("ajeno", EstadoPedido.RECIBIDO, clienteId = "otro-cliente")
        val repository = FakeOrderRepository(initialOrders = listOf(own, other), operationDelayMillis = 0L)

        val result = ConsultarPedidosPorRolUseCase(repository)(RolUsuario.CLIENTE)

        assertTrue(result is com.tiochepe.delivery.core.AppResult.Success)
        assertEquals(listOf("propio"), result.data.map { it.id })
    }

    @Test
    fun politica_de_visibilidad_por_rol_y_estado() {
        // M5: mismo criterio que pedidos/{id}/privado/entrega en firestore.rules.
        EstadoPedido.entries.forEach { estado ->
            assertFalse(RolUsuario.COCINA.canViewDeliveryData(estado))
            assertTrue(RolUsuario.CLIENTE.canViewDeliveryData(estado))
            assertTrue(RolUsuario.ADMIN.canViewDeliveryData(estado))
            assertEquals(estado == EstadoPedido.RECIBIDO, RolUsuario.RECEPCION.canViewDeliveryData(estado))
            assertEquals(estado == EstadoPedido.EN_CAMINO, RolUsuario.REPARTIDOR.canViewDeliveryData(estado))
        }
    }

    @Test
    fun cocina_no_expone_telefono_direccion_ni_referencia_en_modelo_ui() {
        val ui = secureOrder("cocina", EstadoPedido.CONFIRMADO).toUiForRole(RolUsuario.COCINA)

        assertNull(ui.telefonoEntrega)
        assertNull(ui.direccionEntrega)
        assertNull(ui.referenciaEntrega)
        assertTrue(ui.productos.isNotEmpty())
    }

    @Test
    fun repartidor_asignado_si_expone_direccion_y_referencia_operativa() {
        val ui = secureOrder("reparto", EstadoPedido.EN_CAMINO).toUiForRole(RolUsuario.REPARTIDOR)

        assertEquals("999888777", ui.telefonoEntrega)
        assertEquals("Jr. Las Brasas 456", ui.direccionEntrega)
        assertEquals("Puerta azul", ui.referenciaEntrega)
    }

    @Test
    fun recepcion_muestra_datos_necesarios_para_confirmar() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(secureOrder("recibido", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )
        val holder = recepcionHolder(holderScope(), repository)

        holder.onEvent(RecepcionScreenEvent.Load)
        advanceUntilIdle()

        val state = holder.state.value.ordersState
        assertTrue(state is UiState.Success)
        assertEquals("999888777", state.data.first().telefonoEntrega)
        assertEquals("Jr. Las Brasas 456", state.data.first().direccionEntrega)
        assertEquals("Puerta azul", state.data.first().referenciaEntrega)
    }

    @Test
    fun cocina_stateholder_oculta_datos_sensibles() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(secureOrder("confirmado", EstadoPedido.CONFIRMADO)),
            operationDelayMillis = 0L
        )
        val holder = cocinaHolder(holderScope(), repository)

        holder.onEvent(CocinaScreenEvent.Load)
        advanceUntilIdle()

        val state = holder.state.value.ordersState
        assertTrue(state is UiState.Success)
        assertNull(state.data.first().telefonoEntrega)
        assertNull(state.data.first().direccionEntrega)
        assertNull(state.data.first().referenciaEntrega)
        // M4: la lista no trae items; cocina ve el resumen guardado en el pedido.
        assertTrue(state.data.first().productos.isEmpty())
        assertTrue(state.data.first().resumenProductos.orEmpty().contains("1x"))
    }

    @Test
    fun repartidor_stateholder_muestra_direccion_y_referencia_de_su_pedido() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(
                secureOrder("camino", EstadoPedido.EN_CAMINO).copy(
                    repartidorId = "repartidor-demo",
                    repartidorNombre = "Repartidor Demo"
                )
            ),
            operationDelayMillis = 0L
        )
        val holder = repartidorHolder(holderScope(), repository)

        holder.onEvent(RepartidorScreenEvent.Load)
        advanceUntilIdle()

        val state = holder.state.value.ordersState
        assertTrue(state is UiState.Success)
        assertEquals("Jr. Las Brasas 456", state.data.first().direccionEntrega)
        assertEquals("Puerta azul", state.data.first().referenciaEntrega)
    }

    @Test
    fun cierre_de_sesion_limpia_estado_visible_del_cliente() = runTest {
        val holder = clienteHolder(holderScope())

        holder.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Av. Privada 123"))
        holder.onEvent(ClienteScreenEvent.DeliveryReferenceChanged("Referencia privada"))

        holder.clearPrivateState()

        assertTrue(holder.state.value.catalogState is UiState.Idle)
        assertTrue(holder.state.value.historyState is UiState.Idle)
        assertTrue(holder.state.value.cartItems.isEmpty())
        assertEquals("", holder.state.value.direccionEntrega)
        assertEquals("", holder.state.value.referenciaEntrega)
    }

    @Test
    fun cambio_de_cuenta_no_conserva_datos_del_cliente_anterior() = runTest {
        val holder = clienteHolder(holderScope())

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Dato de cuenta anterior"))
        holder.clearPrivateState()
        holder.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()

        assertTrue(holder.state.value.cartItems.isEmpty())
        assertEquals("", holder.state.value.direccionEntrega)
        assertEquals("", holder.state.value.referenciaEntrega)
    }

    @Test
    fun errores_de_red_y_permiso_son_amigables() {
        val network = AppError.NoConnection.toUserMessage()
        val permission = AppError.PermissionDenied.toUserMessage()

        assertTrue(network.contains("conexi"))
        assertTrue(permission.contains("permiso"))
        assertFalse(network.contains("Firebase"))
        assertFalse(permission.contains("PERMISSION_DENIED"))
    }

    @Test
    fun carrito_mantiene_precio_y_total_correctos() = runTest {
        val holder = clienteHolder(holderScope())

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()
        holder.onEvent(ClienteScreenEvent.IncreaseQuantity(FakeData.productos.first().id))
        advanceUntilIdle()

        assertEquals("S/ 30.00", holder.state.value.subtotalTexto)
        assertEquals("S/ 3.00", holder.state.value.deliveryTexto)
        assertEquals("S/ 33.00", holder.state.value.totalTexto)
    }

    @Test
    fun agregar_producto_permanece_en_catalogo() = runTest {
        val holder = clienteHolder(holderScope())

        holder.onEvent(ClienteScreenEvent.AddProduct(FakeData.productos.first().id))
        advanceUntilIdle()

        assertEquals("catalogo", holder.state.value.selectedSection.key)
    }

    @Test
    fun especificacion_del_logo_cubre_login_y_registro() {
        assertEquals("Logo Tío Chepe Delivery", TioChepeLogoSpec.ContentDescription)
        assertTrue(TioChepeLogoSpec.Concept.contains("TC"))
        assertTrue(TioChepeLogoSpec.isRequiredPlacement(LogoPlacement.LOGIN))
        assertTrue(TioChepeLogoSpec.isRequiredPlacement(LogoPlacement.REGISTER))
    }

    private fun clienteHolder(scope: CoroutineScope): ClienteStateHolder {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orders),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orders),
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

    private fun secureOrder(
        id: String,
        status: EstadoPedido,
        clienteId: String = "cliente-demo"
    ): Pedido {
        return Pedido(
            id = id,
            clienteId = clienteId,
            telefonoEntrega = "999888777",
            direccionEntrega = "Jr. Las Brasas 456",
            referenciaEntrega = "Puerta azul",
            metodoPago = MetodoPagoPedido.EFECTIVO,
            observaciones = "Pedido regular",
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
            solicitudId = id,
            resumenItems = "1x ${FakeData.productos.first().nombre}",
            cantidadItems = 1
        )
    }
}
