package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CrearPedidoLocalUseCase
import com.tiochepe.delivery.presentation.common.toUiForRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class P10OrderPersistenceAndDriverTest {
    @Test
    fun metodo_pago_efectivo_yape_y_plin_son_validos() {
        val allowed = listOf(
            MetodoPagoPedido.EFECTIVO,
            MetodoPagoPedido.YAPE,
            MetodoPagoPedido.PLIN
        )

        allowed.forEach { value ->
            assertTrue(MetodoPagoPedido.esValido(value), "$value debe ser aceptado")
        }
    }

    @Test
    fun pedido_guarda_metodo_pago_en_valor_firestore() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)

        val result = ConfirmarPedidoUseCase(repository)(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "p10-metodo",
            metodoPago = "Yape",
            direccionEntrega = "Jr. Las Brasas 456"
        )

        assertTrue(result is AppResult.Success)
        assertEquals(MetodoPagoPedido.YAPE, result.data.metodoPago)
        assertEquals(MetodoPagoPedido.YAPE, repository.currentOrders().first().metodoPago)
    }

    @Test
    fun pedido_guarda_efectivo_y_plin() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val methods = listOf(MetodoPagoPedido.EFECTIVO, MetodoPagoPedido.PLIN)

        methods.forEachIndexed { index, method ->
            val result = ConfirmarPedidoUseCase(repository)(
                carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
                clienteId = "cliente-demo",
                solicitudId = "p12-metodo-$index",
                metodoPago = method,
                direccionEntrega = "Jr. Las Brasas 456"
            )

            assertTrue(result is AppResult.Success)
        }

        assertEquals(methods, repository.currentOrders().map { order -> order.metodoPago })
    }


    @Test
    fun pedido_guarda_observacion_cliente() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)

        val result = ConfirmarPedidoUseCase(repository)(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "p10-observacion",
            metodoPago = MetodoPagoPedido.PLIN,
            observacionCliente = "sin aji",
            direccionEntrega = "Jr. Las Brasas 456"
        )

        assertTrue(result is AppResult.Success)
        assertEquals("sin aji", repository.currentOrders().first().observacionCliente)
    }

    @Test
    fun metodo_pago_invalido_se_rechaza() {
        val result = CrearPedidoLocalUseCase()(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "p10-metodo-invalido",
            metodoPago = "tarjeta"
        )

        assertTrue(result is AppResult.Failure)
        assertTrue(result.error is AppError.Validation)
    }

    @Test
    fun observacion_vacia_es_valida() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)

        val result = ConfirmarPedidoUseCase(repository)(
            carrito = listOf(ItemCarrito(FakeData.productos.first(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "p10-observacion-vacia",
            observacionCliente = "",
            direccionEntrega = "Jr. Las Brasas 456"
        )

        assertTrue(result is AppResult.Success)
        assertEquals("", result.data.observacionCliente)
    }

    @Test
    fun recepcion_ve_metodo_pago_y_observacion() {
        val ui = order(
            id = "recepcion",
            status = EstadoPedido.RECIBIDO,
            metodoPago = MetodoPagoPedido.YAPE,
            observacion = "sin aji"
        ).toUiForRole(RolUsuario.RECEPCION)

        assertEquals("Yape", ui.metodoPago)
        assertEquals("sin aji", ui.observacionCliente)
    }

    @Test
    fun cocina_no_ve_direccion_telefono_ni_referencia() {
        val ui = order(
            id = "cocina",
            status = EstadoPedido.CONFIRMADO,
            metodoPago = MetodoPagoPedido.EFECTIVO,
            observacion = "sin sal"
        ).toUiForRole(RolUsuario.COCINA)

        assertNull(ui.telefonoEntrega)
        assertNull(ui.direccionEntrega)
        assertNull(ui.referenciaEntrega)
        assertNull(ui.metodoPago)
        assertEquals("sin sal", ui.observacionCliente)
    }

    @Test
    fun repartidor_toma_pedido_y_guarda_identidad() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("listo", EstadoPedido.LISTO_ENTREGA)),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-10",
            currentRepartidorName = "Rosa Reparto"
        )

        val result = repository.changeStatus("listo", EstadoPedido.EN_CAMINO)

        assertTrue(result is AppResult.Success)
        val assigned = repository.currentOrders().first()
        assertEquals("rep-10", assigned.repartidorId)
        assertEquals("Rosa Reparto", assigned.repartidorNombre)
    }

    @Test
    fun repartidor_asignado_puede_marcar_entregado() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("en-camino", EstadoPedido.EN_CAMINO, repartidorId = "rep-10")),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-10",
            currentRepartidorName = "Rosa Reparto"
        )

        val result = repository.changeStatus("en-camino", EstadoPedido.ENTREGADO)

        assertTrue(result is AppResult.Success)
        assertEquals(EstadoPedido.ENTREGADO, repository.currentOrders().first().estado)
        assertEquals("rep-10", repository.currentOrders().first().repartidorId)
    }

    @Test
    fun pedido_en_estado_distinto_no_pasa_a_en_camino() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("recibido", EstadoPedido.RECIBIDO)),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-10",
            currentRepartidorName = "Rosa Reparto"
        )

        val result = repository.changeStatus("recibido", EstadoPedido.EN_CAMINO)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.InvalidTransition, result.error)
    }

    @Test
    fun otro_repartidor_no_ve_pedido_en_camino_ajeno() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(
                order(
                    id = "en-camino",
                    status = EstadoPedido.EN_CAMINO,
                    repartidorId = "rep-10",
                    repartidorNombre = "Rosa Reparto"
                )
            ),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-20",
            currentRepartidorName = "Otro Repartidor"
        )

        val result = repository.observeOrdersForRole(RolUsuario.REPARTIDOR).first()

        assertTrue(result is AppResult.Success)
        assertTrue(result.data.isEmpty())
    }

    @Test
    fun otro_repartidor_no_sobrescribe_asignacion_existente() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(
                order(
                    id = "listo-asignado",
                    status = EstadoPedido.LISTO_ENTREGA,
                    repartidorId = "rep-10",
                    repartidorNombre = "Rosa Reparto"
                )
            ),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-20",
            currentRepartidorName = "Otro Repartidor"
        )

        val result = repository.changeStatus("listo-asignado", EstadoPedido.EN_CAMINO)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.PermissionDenied, result.error)
    }

    @Test
    fun admin_ve_repartidor_asignado() {
        val ui = order(
            id = "admin",
            status = EstadoPedido.EN_CAMINO,
            repartidorId = "rep-10",
            repartidorNombre = "Rosa Reparto"
        ).toUiForRole(RolUsuario.ADMIN)

        assertEquals("Rosa Reparto", ui.repartidorNombre)
    }

    @Test
    fun historial_registra_asignacion_en_camino() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(order("historial", EstadoPedido.LISTO_ENTREGA)),
            operationDelayMillis = 0L,
            currentRepartidorId = "rep-10",
            currentRepartidorName = "Rosa Reparto"
        )

        repository.changeStatus("historial", EstadoPedido.EN_CAMINO)

        val latest = repository.historyEntries("historial").last()
        assertEquals(EstadoPedido.LISTO_ENTREGA, latest.estadoAnterior)
        assertEquals(EstadoPedido.EN_CAMINO, latest.estadoNuevo)
        assertEquals("rep-10", latest.usuarioId)
        assertTrue(latest.observacion.contains("repartidor"))
    }

    private fun order(
        id: String,
        status: EstadoPedido,
        metodoPago: String = MetodoPagoPedido.EFECTIVO,
        observacion: String = "",
        repartidorId: String? = null,
        repartidorNombre: String? = null
    ): Pedido {
        return Pedido(
            id = id,
            clienteId = "cliente-demo",
            telefonoEntrega = "999888777",
            direccionEntrega = "Jr. Las Brasas 456",
            referenciaEntrega = "Puerta azul",
            metodoPago = metodoPago,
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
