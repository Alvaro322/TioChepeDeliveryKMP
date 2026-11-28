package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.CrearPedidoLocalUseCase
import com.tiochepe.delivery.domain.usecase.ValidarPedidoVacioUseCase
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.common.toUi
import com.tiochepe.delivery.presentation.common.toUiForRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class P9AuditCorrectionTest {
    @Test
    fun metodo_de_pago_por_defecto_es_efectivo() {
        val draft = CrearPedidoLocalUseCase()(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "pago-default",
            direccionEntrega = "Jr. Las Brasas 456"
        )

        assertTrue(draft is AppResult.Success)
        assertEquals(MetodoPagoPedido.EFECTIVO, draft.data.metodoPago)
    }

    @Test
    fun cliente_selecciona_metodo_de_pago_y_observacion() = runTest {
        val holder = clienteHolder(holderScope())

        holder.onEvent(ClienteScreenEvent.PaymentMethodChanged(MetodoPagoPedido.YAPE))
        holder.onEvent(ClienteScreenEvent.OrderObservationChanged("sin ají"))
        advanceUntilIdle()

        assertEquals(MetodoPagoPedido.YAPE, holder.state.value.metodoPago)
        assertEquals("sin ají", holder.state.value.observacionCliente)
    }

    @Test
    fun pedido_guarda_metodo_de_pago_y_observacion_en_repositorio() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val result = ConfirmarPedidoUseCase(repository)(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "pedido-yape",
            direccionEntrega = "Jr. Las Brasas 456",
            metodoPago = MetodoPagoPedido.YAPE,
            observacionCliente = "más cremas"
        )

        assertTrue(result is AppResult.Success)
        assertEquals(MetodoPagoPedido.YAPE, result.data.metodoPago)
        assertEquals("más cremas", result.data.observacionCliente)
        assertEquals("más cremas", repository.currentOrders().first().observacionCliente)
    }

    @Test
    fun pedido_recalcula_total_y_detecta_precio_cambiado() = runTest {
        val staleProduct = FakeData.productos.first()
        val officialProduct = staleProduct.copy(precioCentimos = staleProduct.precioCentimos + 100L)
        val products = FakeProductRepository(initialProducts = listOf(officialProduct), operationDelayMillis = 0L)
        val orders = FakeOrderRepository(operationDelayMillis = 0L)

        val result = ConfirmarPedidoUseCase(orders, productRepository = products)(
            carrito = listOf(ItemCarrito(staleProduct, 1)),
            clienteId = "cliente-demo",
            solicitudId = "precio-cambiado",
            direccionEntrega = "Jr. Las Brasas 456"
        )

        assertTrue(result is AppResult.Failure)
        assertTrue(result.error is AppError.Validation)
        assertTrue(orders.currentOrders().isEmpty())
    }

    @Test
    fun carrito_vacio_sigue_sin_crear_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val result = ConfirmarPedidoUseCase(repository)(
            carrito = emptyList(),
            clienteId = "cliente-demo",
            solicitudId = "vacio",
            direccionEntrega = "Jr. Las Brasas 456"
        )

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.EmptyOrder, result.error)
    }

    @Test
    fun repartidor_toma_pedido_y_queda_asignado() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("listo", EstadoPedido.LISTO_ENTREGA)),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-1",
            currentRepartidorName = "Rosa Reparto"
        )

        val result = repository.changeStatus("listo", EstadoPedido.EN_CAMINO)

        assertTrue(result is AppResult.Success)
        val assigned = repository.currentOrders().first()
        assertEquals("rep-1", assigned.repartidorId)
        assertEquals("Rosa Reparto", assigned.repartidorNombre)
    }

    @Test
    fun otro_repartidor_no_ve_pedido_en_camino_ajeno() = runTest {
        val assignedOrder = order(
            id = "en-camino",
            status = EstadoPedido.EN_CAMINO,
            repartidorId = "rep-1",
            repartidorNombre = "Rosa Reparto"
        )
        val repository = FakeOrderRepository(
            initialOrders = listOf(assignedOrder),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-2",
            currentRepartidorName = "Otro Repartidor"
        )

        val result = repository.observeOrdersForRole(RolUsuario.REPARTIDOR).first()

        assertTrue(result is AppResult.Success)
        assertTrue(result.data.isEmpty())
    }

    @Test
    fun pedido_entregado_mantiene_repartidor_asignado() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("listo", EstadoPedido.LISTO_ENTREGA)),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-1",
            currentRepartidorName = "Rosa Reparto"
        )

        repository.changeStatus("listo", EstadoPedido.EN_CAMINO)
        repository.changeStatus("listo", EstadoPedido.ENTREGADO)

        val delivered = repository.currentOrders().first()
        assertEquals(EstadoPedido.ENTREGADO, delivered.estado)
        assertEquals("rep-1", delivered.repartidorId)
        assertEquals("Rosa Reparto", delivered.repartidorNombre)
    }

    @Test
    fun historial_completo_queda_ordenado_por_transiciones() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("pedido", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )

        repository.changeStatus("pedido", EstadoPedido.CONFIRMADO)
        repository.changeStatus("pedido", EstadoPedido.EN_PREPARACION)

        val history = repository.historyEntries("pedido")
        assertEquals(listOf(EstadoPedido.CONFIRMADO, EstadoPedido.EN_PREPARACION), history.map { it.estadoNuevo })
        assertEquals(2, repository.currentOrders().first().historial.size)
    }

    @Test
    fun ui_muestra_historial_completo_si_esta_disponible() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("pedido", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L
        )
        repository.changeStatus("pedido", EstadoPedido.CONFIRMADO)
        repository.changeStatus("pedido", EstadoPedido.EN_PREPARACION)

        val ui = repository.currentOrders().first().toUi()

        assertEquals(2, ui.historialTextos.size)
        assertTrue(ui.historialTextos.first().contains("confirmado"))
    }

    @Test
    fun admin_ve_repartidor_asignado_si_existe() {
        val ui = order(
            id = "admin",
            status = EstadoPedido.EN_CAMINO,
            repartidorId = "rep-1",
            repartidorNombre = "Rosa Reparto"
        ).toUiForRole(RolUsuario.ADMIN)

        assertEquals("Rosa Reparto", ui.repartidorNombre)
    }

    @Test
    fun observacion_aparece_en_modelo_ui() {
        val ui = order("obs", EstadoPedido.RECIBIDO, observacion = "sin ají").toUi()

        assertEquals("sin ají", ui.observacionCliente)
    }

    @Test
    fun validacion_pedido_vacio_sigue_activa() {
        val result = ValidarPedidoVacioUseCase()(emptyList())

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.EmptyOrder, result.error)
    }

    private fun clienteHolder(scope: CoroutineScope): ClienteStateHolder {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orders, productRepository = products),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orders),
            scope = scope,
            loadDelayMillis = 0L
        )
    }

    private fun order(
        id: String,
        status: EstadoPedido,
        repartidorId: String? = null,
        repartidorNombre: String? = null,
        observacion: String = ""
    ): Pedido {
        return Pedido(
            id = id,
            clienteId = "cliente-demo",
            telefonoEntrega = "999888777",
            direccionEntrega = "Jr. Las Brasas 456",
            referenciaEntrega = "Puerta azul",
            metodoPago = MetodoPagoPedido.EFECTIVO,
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
            solicitudId = id
        )
    }
}
