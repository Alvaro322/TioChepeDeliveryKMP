package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.domain.model.AccesoDatosEntrega
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** M5: telefono, direccion y referencia en pedidos/{id}/privado/entrega. */
@OptIn(ExperimentalCoroutinesApi::class)
class M5PrivacidadEntregaTest {

    @Test
    fun crear_pedido_guarda_datos_de_entrega_aparte_del_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val creado = repository.createOrder(nuevoPedido()) as AppResult.Success

        val principal = repository.currentOrders().single()
        assertNull(principal.telefonoEntrega)
        assertNull(principal.direccionEntrega)
        assertNull(principal.referenciaEntrega)

        val privado = assertNotNull(repository.datosEntregaGuardados(creado.data.id))
        assertEquals("999888777", privado.telefono)
        assertEquals("Jr. Las Brasas 456", privado.direccion)
        assertEquals("Puerta azul", privado.referencia)
    }

    @Test
    fun cocina_no_recibe_ni_lee_datos_de_entrega() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.CONFIRMADO)

        val lista = repository.observeOrdersForRole(RolUsuario.COCINA).first() as AppResult.Success
        assertNull(lista.data.single().direccionEntrega)
        assertNull(lista.data.single().telefonoEntrega)

        val detalle = repository.obtenerDetallePedido(id, RolUsuario.COCINA) as AppResult.Success
        assertNull(detalle.data.direccionEntrega)
        assertNull(detalle.data.telefonoEntrega)
        assertNull(detalle.data.referenciaEntrega)
        assertEquals(0, repository.lecturasEntrega)
    }

    @Test
    fun recepcion_ve_entrega_solo_mientras_el_pedido_esta_recibido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.RECIBIDO)

        val lista = repository.observeOrdersForRole(RolUsuario.RECEPCION).first() as AppResult.Success
        assertEquals("Jr. Las Brasas 456", lista.data.single().direccionEntrega)
        assertEquals("999888777", lista.data.single().telefonoEntrega)

        repository.changeStatus(id, EstadoPedido.CONFIRMADO)
        val despues = repository.obtenerDetallePedido(id, RolUsuario.RECEPCION) as AppResult.Success
        assertNull(despues.data.direccionEntrega)
        assertNull(despues.data.telefonoEntrega)
    }

    @Test
    fun repartidor_ve_entrega_solo_despues_de_tomar_el_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.LISTO_ENTREGA)

        val disponible = repository.observeOrdersForRole(RolUsuario.REPARTIDOR).first() as AppResult.Success
        assertNull(disponible.data.single().direccionEntrega)
        assertNull(disponible.data.single().toUiForRole(RolUsuario.REPARTIDOR).direccionEntrega)

        repository.changeStatus(id, EstadoPedido.EN_CAMINO)
        val asignado = repository.observeOrdersForRole(RolUsuario.REPARTIDOR).first() as AppResult.Success
        val ui = asignado.data.single().toUiForRole(RolUsuario.REPARTIDOR)
        assertEquals("Jr. Las Brasas 456", ui.direccionEntrega)
        assertEquals("Puerta azul", ui.referenciaEntrega)
        assertEquals("999888777", ui.telefonoEntrega)
    }

    @Test
    fun otro_repartidor_no_puede_leer_la_entrega() {
        val asignado = pedidoAntiguo("p", EstadoPedido.EN_CAMINO).copy(repartidorId = "repartidor-a")

        assertTrue(AccesoDatosEntrega.puedeLeer(RolUsuario.REPARTIDOR, asignado, "repartidor-a"))
        assertFalse(AccesoDatosEntrega.puedeLeer(RolUsuario.REPARTIDOR, asignado, "repartidor-b"))
        assertFalse(AccesoDatosEntrega.puedeLeer(RolUsuario.REPARTIDOR, asignado.copy(repartidorId = null), "repartidor-a"))
        assertFalse(AccesoDatosEntrega.puedeLeer(RolUsuario.CLIENTE, asignado, "otro-cliente"))
        assertFalse(AccesoDatosEntrega.puedeLeer(RolUsuario.COCINA, asignado, "cocina"))
        assertTrue(AccesoDatosEntrega.puedeLeer(RolUsuario.ADMIN, asignado, "admin"))
    }

    @Test
    fun cliente_ve_su_entrega_en_el_detalle_sin_leerla_en_la_lista() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.RECIBIDO)

        val lista = repository.observeMyOrders().first() as AppResult.Success
        assertNull(lista.data.single().direccionEntrega)
        assertEquals(0, repository.lecturasEntrega)

        val holder = DetallePedidoStateHolder(ObtenerDetallePedidoUseCase(repository), scope = holderScope())
        holder.onEvent(DetallePedidoEvent.Abrir(id, RolUsuario.CLIENTE))
        advanceUntilIdle()
        val estado = holder.state.value.detalleState
        assertTrue(estado is UiState.Success)
        assertEquals("Jr. Las Brasas 456", estado.data.direccionEntrega)
        assertEquals("999888777", estado.data.telefonoEntrega)
        assertEquals(1, repository.lecturasEntrega)
    }

    @Test
    fun admin_ve_la_entrega_en_el_detalle() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.EN_PREPARACION)

        val detalle = repository.obtenerDetallePedido(id, RolUsuario.ADMIN) as AppResult.Success
        assertEquals("Jr. Las Brasas 456", detalle.data.toUiForRole(RolUsuario.ADMIN).direccionEntrega)
    }

    @Test
    fun pedido_antiguo_sin_subdocumento_usa_los_campos_viejos() = runTest {
        val repository = FakeOrderRepository(
            initialOrders = listOf(
                pedidoAntiguo("viejo-recibido", EstadoPedido.RECIBIDO),
                pedidoAntiguo("viejo-cocina", EstadoPedido.CONFIRMADO)
            ),
            operationDelayMillis = 0L
        )
        assertNull(repository.datosEntregaGuardados("viejo-recibido"))

        val recepcion = repository.observeOrdersForRole(RolUsuario.RECEPCION).first() as AppResult.Success
        assertEquals("Av. Antigua 1", recepcion.data.single().direccionEntrega)
        assertEquals("988777666", recepcion.data.single().telefonoEntrega)

        val detalle = repository.obtenerDetallePedido("viejo-recibido", RolUsuario.CLIENTE) as AppResult.Success
        assertEquals("Casa verde", detalle.data.referenciaEntrega)

        // Aunque el pedido antiguo tenga los campos viejos, cocina no los recibe.
        val cocina = repository.observeOrdersForRole(RolUsuario.COCINA).first() as AppResult.Success
        assertNull(cocina.data.single().direccionEntrega)
        assertNull(cocina.data.single().telefonoEntrega)
    }

    // --- Helpers ---

    private suspend fun crearYAvanzar(repository: FakeOrderRepository, hasta: EstadoPedido): String {
        val creado = repository.createOrder(nuevoPedido()) as AppResult.Success
        val id = creado.data.id
        val camino = listOf(
            EstadoPedido.CONFIRMADO,
            EstadoPedido.EN_PREPARACION,
            EstadoPedido.LISTO_ENTREGA,
            EstadoPedido.EN_CAMINO
        )
        for (estado in camino.take(camino.indexOf(hasta) + 1)) {
            assertTrue(repository.changeStatus(id, estado) is AppResult.Success)
        }
        return id
    }

    private fun nuevoPedido() = Pedido(
        id = "",
        clienteId = "cliente-demo",
        telefonoEntrega = "999888777",
        direccionEntrega = "Jr. Las Brasas 456",
        referenciaEntrega = "Puerta azul",
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = listOf(DetallePedido("p1", "Pollo 1/4", 1, 1800L)),
        totalCentimos = 1800L,
        estado = EstadoPedido.RECIBIDO
    )

    /** Pedido creado antes de M5: los datos de entrega estan en el documento del pedido. */
    private fun pedidoAntiguo(id: String, estado: EstadoPedido) = Pedido(
        id = id,
        clienteId = "cliente-demo",
        telefonoEntrega = "988777666",
        direccionEntrega = "Av. Antigua 1",
        referenciaEntrega = "Casa verde",
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = listOf(DetallePedido("p1", "Pollo 1/4", 1, 1800L)),
        totalCentimos = 1800L,
        estado = estado,
        fechaCreacionMillis = 1_000L
    )
}
