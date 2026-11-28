package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.usecase.AgregarProductoAlCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CalcularResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CrearPedidoLocalUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeRepositoryTest {
    @Test
    fun catalogo_exitoso() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)
        val result = repository.observeCatalog().first()

        assertTrue(result is AppResult.Success)
        assertEquals(6, result.data.size)
        assertEquals("1/2 Pollo a la Brasa", result.data.first().nombre)
    }

    @Test
    fun catalogo_vacio() = runTest {
        val repository = FakeProductRepository(
            initialResult = AppResult.Success(emptyList()),
            operationDelayMillis = 0L
        )
        val result = repository.observeCatalog().first()

        assertTrue(result is AppResult.Success)
        assertTrue(result.data.isEmpty())
    }

    @Test
    fun producto_no_disponible_no_aparece_en_catalogo() = runTest {
        val agotado = FakeData.productos.first().copy(disponible = false)
        val repository = FakeProductRepository(
            initialProducts = listOf(agotado, FakeData.productos[1]),
            operationDelayMillis = 0L
        )

        val result = repository.observeCatalog().first()

        assertTrue(result is AppResult.Success)
        assertEquals(listOf(FakeData.productos[1].id), result.data.map { it.id })
    }

    @Test
    fun error_simulado() = runTest {
        val repository = FakeProductRepository(
            initialResult = AppResult.Failure(AppError.ServerError),
            operationDelayMillis = 0L
        )
        val result = repository.getProduct("pollo-cuarto")

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.ServerError, result.error)
    }

    @Test
    fun agregar_al_carrito() {
        val product = FakeData.productos.first()
        val result = AgregarProductoAlCarritoUseCase()(emptyList(), product)

        assertTrue(result is AppResult.Success)
        assertEquals(1, result.data.size)
        assertEquals(1, result.data.first().cantidad)
    }

    @Test
    fun cantidades() {
        val product = FakeData.productos.first()
        val cart = listOf(ItemCarrito(product, 1))
        val result = CambiarCantidadCarritoUseCase()(cart, product.id, 3)

        assertTrue(result is AppResult.Success)
        assertEquals(3, result.data.first().cantidad)
    }

    @Test
    fun doble_confirmacion() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val cart = listOf(ItemCarrito(FakeData.productos.first(), 1))
        val draft = CrearPedidoLocalUseCase()(cart, "cliente-demo", "misma-solicitud")
        assertTrue(draft is AppResult.Success)

        val first = repository.createOrder(draft.data)
        val second = repository.createOrder(draft.data)

        assertTrue(first is AppResult.Success)
        assertTrue(second is AppResult.Failure)
        assertEquals(AppError.DuplicateOrder, second.error)
    }

    @Test
    fun pedido_recibido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val draft = CrearPedidoLocalUseCase()(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 2)),
            clienteId = "cliente-demo",
            solicitudId = "pedido-recibido"
        )
        assertTrue(draft is AppResult.Success)

        val created = repository.createOrder(draft.data)

        assertTrue(created is AppResult.Success)
        assertEquals(EstadoPedido.RECIBIDO, created.data.estado)
    }

    @Test
    fun historial_inicial_al_crear_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val draft = CrearPedidoLocalUseCase()(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "historial-inicial"
        )
        assertTrue(draft is AppResult.Success)

        val created = repository.createOrder(draft.data)

        assertTrue(created is AppResult.Success)
        val history = repository.historyEntries(created.data.id)
        assertEquals(1, history.size)
        assertEquals(null, history.first().estadoAnterior)
        assertEquals(EstadoPedido.RECIBIDO, history.first().estadoNuevo)
        assertEquals("cliente", history.first().rolVisual)
        assertEquals("Pedido registrado por el cliente", history.first().observacion)
    }

    @Test
    fun crear_pedido_correcto_desde_carrito() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val cart = listOf(ItemCarrito(FakeData.productos.first(), 2))

        val result = ConfirmarPedidoUseCase(repository)(cart, "cliente-demo", "crear-pedido-correcto")

        assertTrue(result is AppResult.Success)
        assertEquals(EstadoPedido.RECIBIDO, result.data.estado)
        assertEquals(1, repository.currentOrders().size)
        assertEquals(3300L, result.data.totalCentimos)
    }

    @Test
    fun carrito_vacio_no_crea_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)

        val result = ConfirmarPedidoUseCase(repository)(emptyList(), "cliente-demo", "pedido-vacio")

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.EmptyOrder, result.error)
        assertTrue(repository.currentOrders().isEmpty())
    }

    @Test
    fun transicion_valida() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)
        val result = repository.changeStatus("pedido-test", EstadoPedido.CONFIRMADO)

        assertTrue(result is AppResult.Success)
        assertEquals(EstadoPedido.CONFIRMADO, repository.currentOrders().first().estado)
    }

    @Test
    fun historial_al_confirmar() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)

        val result = repository.changeStatus("pedido-test", EstadoPedido.CONFIRMADO)

        assertTrue(result is AppResult.Success)
        assertHistory(repository, EstadoPedido.RECIBIDO, EstadoPedido.CONFIRMADO, "recepcion")
    }

    @Test
    fun recepcion_cancela_pedido() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)

        val result = CambiarEstadoPedidoUseCase(repository)("pedido-test", EstadoPedido.CANCELADO)

        assertTrue(result is AppResult.Success)
        assertEquals(EstadoPedido.CANCELADO, repository.currentOrders().first().estado)
    }

    @Test
    fun historial_al_cancelar() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)

        val result = repository.changeStatus("pedido-test", EstadoPedido.CANCELADO)

        assertTrue(result is AppResult.Success)
        assertHistory(repository, EstadoPedido.RECIBIDO, EstadoPedido.CANCELADO, "recepcion")
    }

    @Test
    fun cocina_avanza_estado() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.CONFIRMADO)

        val preparing = CambiarEstadoPedidoUseCase(repository)("pedido-test", EstadoPedido.EN_PREPARACION)
        val ready = CambiarEstadoPedidoUseCase(repository)("pedido-test", EstadoPedido.LISTO_ENTREGA)

        assertTrue(preparing is AppResult.Success)
        assertTrue(ready is AppResult.Success)
        assertEquals(EstadoPedido.LISTO_ENTREGA, repository.currentOrders().first().estado)
    }

    @Test
    fun historial_al_pasar_a_en_preparacion() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.CONFIRMADO)

        val result = repository.changeStatus("pedido-test", EstadoPedido.EN_PREPARACION)

        assertTrue(result is AppResult.Success)
        assertHistory(repository, EstadoPedido.CONFIRMADO, EstadoPedido.EN_PREPARACION, "cocina")
    }

    @Test
    fun historial_al_pasar_a_listo_para_entrega() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.EN_PREPARACION)

        val result = repository.changeStatus("pedido-test", EstadoPedido.LISTO_ENTREGA)

        assertTrue(result is AppResult.Success)
        assertHistory(repository, EstadoPedido.EN_PREPARACION, EstadoPedido.LISTO_ENTREGA, "cocina")
    }

    @Test
    fun repartidor_entrega_pedido() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.LISTO_ENTREGA)

        val onWay = CambiarEstadoPedidoUseCase(repository)("pedido-test", EstadoPedido.EN_CAMINO)
        val delivered = CambiarEstadoPedidoUseCase(repository)("pedido-test", EstadoPedido.ENTREGADO)

        assertTrue(onWay is AppResult.Success)
        assertTrue(delivered is AppResult.Success)
        assertEquals(EstadoPedido.ENTREGADO, repository.currentOrders().first().estado)
    }

    @Test
    fun historial_al_pasar_a_en_camino() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.LISTO_ENTREGA)

        val result = repository.changeStatus("pedido-test", EstadoPedido.EN_CAMINO)

        assertTrue(result is AppResult.Success)
        assertHistory(repository, EstadoPedido.LISTO_ENTREGA, EstadoPedido.EN_CAMINO, "repartidor")
    }

    @Test
    fun historial_al_entregar() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.EN_CAMINO)

        val result = repository.changeStatus("pedido-test", EstadoPedido.ENTREGADO)

        assertTrue(result is AppResult.Success)
        assertHistory(repository, EstadoPedido.EN_CAMINO, EstadoPedido.ENTREGADO, "repartidor")
    }

    @Test
    fun transicion_invalida() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)
        val result = repository.changeStatus("pedido-test", EstadoPedido.ENTREGADO)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.InvalidTransition, result.error)
    }

    @Test
    fun flujo_completo_hasta_entregado() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)
        val transitions = listOf(
            EstadoPedido.CONFIRMADO,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO_ENTREGA,
            EstadoPedido.EN_CAMINO,
            EstadoPedido.ENTREGADO
        )

        transitions.forEach { next ->
            val result = repository.changeStatus("pedido-test", next)
            assertTrue(result is AppResult.Success)
        }

        assertEquals(EstadoPedido.ENTREGADO, repository.currentOrders().first().estado)
    }

    @Test
    fun ventas_administrativas_solo_de_pedidos_entregados() {
        val delivered = testOrder("pedido-1", EstadoPedido.ENTREGADO, total = 1800L)
        val confirmed = testOrder("pedido-2", EstadoPedido.CONFIRMADO, total = 5000L)
        val canceled = testOrder("pedido-3", EstadoPedido.CANCELADO, total = 2000L)

        val summary = CalcularResumenAdministradorUseCase()(listOf(delivered, confirmed, canceled), FakeData.productos)

        assertEquals(3, summary.totalPedidos)
        assertEquals(1800L, summary.ventasEntregadasCentimos)
        assertEquals(1, summary.cantidadPorEstado[EstadoPedido.ENTREGADO])
        assertEquals(1, summary.cantidadPorEstado[EstadoPedido.CONFIRMADO])
        assertEquals(1, summary.cantidadPorEstado[EstadoPedido.CANCELADO])
    }

    @Test
    fun admin_calcula_conteos_por_estado() {
        val delivered = testOrder("pedido-1", EstadoPedido.ENTREGADO, total = 1800L)
        val received = testOrder("pedido-2", EstadoPedido.RECIBIDO, total = 5000L)
        val canceled = testOrder("pedido-3", EstadoPedido.CANCELADO, total = 2000L)

        val summary = CalcularResumenAdministradorUseCase()(listOf(delivered, received, canceled), FakeData.productos)

        assertEquals(3, summary.totalPedidos)
        assertEquals(1, summary.cantidadPorEstado[EstadoPedido.ENTREGADO])
        assertEquals(1, summary.cantidadPorEstado[EstadoPedido.RECIBIDO])
        assertEquals(1, summary.cantidadPorEstado[EstadoPedido.CANCELADO])
    }

    @Test
    fun admin_incluye_ultimos_cambios() = runTest {
        val repository = repositoryWithOrder(EstadoPedido.RECIBIDO)
        val result = repository.changeStatus("pedido-test", EstadoPedido.CONFIRMADO)
        assertTrue(result is AppResult.Success)

        val summary = CalcularResumenAdministradorUseCase()(repository.currentOrders(), FakeData.productos)

        assertEquals(1, summary.ultimosCambios.size)
        assertEquals(EstadoPedido.CONFIRMADO, summary.ultimosCambios.first().estadoNuevo)
    }

    private fun repositoryWithOrder(status: EstadoPedido): FakeOrderRepository {
        return FakeOrderRepository(
            initialOrders = listOf(testOrder("pedido-test", status, total = 1800L)),
            operationDelayMillis = 0L
        )
    }

    private fun assertHistory(
        repository: FakeOrderRepository,
        previous: EstadoPedido,
        next: EstadoPedido,
        role: String
    ) {
        val latest = repository.historyEntries("pedido-test").last()
        assertEquals(previous, latest.estadoAnterior)
        assertEquals(next, latest.estadoNuevo)
        assertEquals(role, latest.rolVisual)
        assertEquals(next, repository.currentOrders().first().ultimoCambio?.estadoNuevo)
    }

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
