package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerUsuarioActualIdUseCase
import com.tiochepe.delivery.domain.usecase.CrearPedidoLocalUseCase
import com.tiochepe.delivery.domain.usecase.GenerarEnlaceRutaUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import com.tiochepe.delivery.domain.usecase.ValidarUbicacionUseCase
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.common.CENTRO_MAPA_POR_DEFECTO
import com.tiochepe.delivery.presentation.common.ResultadoUbicacion
import com.tiochepe.delivery.presentation.common.ZOOM_MAPA_CIUDAD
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

/** M11A: ubicacion de entrega (lat/lng en pedidos/{id}/privado/entrega) y mapa del repartidor. */
@OptIn(ExperimentalCoroutinesApi::class)
class M11AUbicacionTest {
    private val validar = ValidarUbicacionUseCase()
    private val enlace = GenerarEnlaceRutaUseCase()
    private val pampas = UbicacionEntrega(lat = -12.3988, lng = -74.8702)

    // --- Validacion de coordenadas ---

    @Test
    fun coordenadas_en_rango_y_en_los_bordes_son_validas() {
        assertTrue(validar.esValida(pampas))
        assertTrue(validar.esValida(UbicacionEntrega(90.0, 180.0)))
        assertTrue(validar.esValida(UbicacionEntrega(-90.0, -180.0)))
        assertTrue(validar.esValida(UbicacionEntrega(0.0, 0.0)))
        assertTrue(validar(pampas) is AppResult.Success)
    }

    @Test
    fun latitud_fuera_de_rango_se_rechaza() {
        assertFalse(validar.esValida(UbicacionEntrega(90.0001, 0.0)))
        assertFalse(validar.esValida(UbicacionEntrega(-91.0, 0.0)))
        val resultado = validar(UbicacionEntrega(120.0, 0.0))
        assertTrue(resultado is AppResult.Failure && resultado.error is AppError.Validation)
    }

    @Test
    fun longitud_fuera_de_rango_se_rechaza() {
        assertFalse(validar.esValida(UbicacionEntrega(0.0, 180.0001)))
        assertFalse(validar.esValida(UbicacionEntrega(0.0, -200.0)))
    }

    @Test
    fun nan_e_infinito_no_son_coordenadas() {
        assertFalse(validar.esValida(UbicacionEntrega(Double.NaN, 0.0)))
        assertFalse(validar.esValida(UbicacionEntrega(0.0, Double.NaN)))
        assertFalse(validar.esValida(UbicacionEntrega(Double.POSITIVE_INFINITY, 0.0)))
        assertFalse(validar.esValida(UbicacionEntrega(0.0, Double.NEGATIVE_INFINITY)))
    }

    // --- Pampas, Tayacaja ---

    @Test
    fun mapa_arranca_en_pampas_tayacaja_con_zoom_de_ciudad() {
        assertEquals(UbicacionEntrega(lat = -12.3988, lng = -74.8702), CENTRO_MAPA_POR_DEFECTO)
        assertTrue(validar.esValida(CENTRO_MAPA_POR_DEFECTO))
        assertTrue(ZOOM_MAPA_CIUDAD in 14.0..16.0)
    }

    @Test
    fun direcciones_demo_son_de_pampas_tayacaja() {
        val direcciones = FakeData.direcciones.values.flatten()
        assertTrue(direcciones.isNotEmpty())
        assertTrue(direcciones.all { it.direccion.endsWith("Pampas, Tayacaja") })
    }

    // --- Enlace "Como llegar" ---

    @Test
    fun enlace_de_ruta_usa_destino_lat_lng_con_punto_decimal() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=-12.398800,-74.870200",
            enlace(pampas)
        )
    }

    @Test
    fun enlace_de_ruta_formatea_valores_pequenos_sin_notacion_cientifica() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=0.000010,-0.500000",
            enlace(UbicacionEntrega(0.00001, -0.5))
        )
        assertEquals("-0.000001", GenerarEnlaceRutaUseCase.formatearCoordenada(-0.000001))
        assertEquals("90.000000", GenerarEnlaceRutaUseCase.formatearCoordenada(90.0))
        assertEquals("12.345679", GenerarEnlaceRutaUseCase.formatearCoordenada(12.3456789))
    }

    @Test
    fun enlace_de_ruta_es_null_si_la_ubicacion_no_es_valida() {
        assertNull(enlace(UbicacionEntrega(95.0, 0.0)))
        assertNull(enlace(UbicacionEntrega(Double.NaN, 0.0)))
    }

    // --- Creacion del pedido ---

    @Test
    fun crear_pedido_con_ubicacion_fuera_de_rango_falla_antes_del_repositorio() {
        val resultado = CrearPedidoLocalUseCase()(
            carrito = listOf(ItemCarrito(producto(), 1)),
            clienteId = "cliente-demo",
            solicitudId = "s1",
            direccionEntrega = "Jr. Las Brasas 456",
            ubicacionEntrega = UbicacionEntrega(0.0, 181.0)
        )
        assertTrue(resultado is AppResult.Failure)
    }

    @Test
    fun fake_guarda_lat_lng_en_privado_entrega_y_no_en_el_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val creado = repository.createOrder(nuevoPedido(pampas)) as AppResult.Success

        assertNull(repository.currentOrders().single().ubicacionEntrega)
        assertEquals(pampas, repository.datosEntregaGuardados(creado.data.id)?.ubicacion)
    }

    @Test
    fun fake_rechaza_ubicacion_fuera_de_rango_como_firestore_rules() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val resultado = repository.createOrder(nuevoPedido(UbicacionEntrega(-91.0, 0.0)))

        assertTrue(resultado is AppResult.Failure)
        assertTrue(repository.currentOrders().isEmpty())
    }

    @Test
    fun pedido_sin_ubicacion_se_crea_igual_solo_con_la_direccion() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val creado = repository.createOrder(nuevoPedido(ubicacion = null)) as AppResult.Success

        val privado = assertNotNull(repository.datosEntregaGuardados(creado.data.id))
        assertEquals("Jr. Las Brasas 456", privado.direccion)
        assertNull(privado.ubicacion)
    }

    // --- Quien ve la ubicacion ---

    @Test
    fun cocina_no_ve_la_ubicacion_y_el_repartidor_solo_al_tomar_el_pedido() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.LISTO_ENTREGA)

        val cocina = repository.obtenerDetallePedido(id, RolUsuario.COCINA) as AppResult.Success
        assertNull(cocina.data.ubicacionEntrega)

        val disponible = repository.observeOrdersForRole(RolUsuario.REPARTIDOR).first() as AppResult.Success
        assertNull(disponible.data.single().ubicacionEntrega)

        repository.changeStatus(id, EstadoPedido.EN_CAMINO)
        val asignado = repository.obtenerDetallePedido(id, RolUsuario.REPARTIDOR) as AppResult.Success
        assertEquals(pampas, asignado.data.ubicacionEntrega)
        assertEquals(pampas, asignado.data.toUiForRole(RolUsuario.REPARTIDOR).ubicacionEntrega)
    }

    @Test
    fun otro_repartidor_no_recibe_la_ubicacion() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.EN_CAMINO)
        val otro = FakeOrderRepository(
            initialOrders = repository.currentOrders(),
            operationDelayMillis = 0L,
            currentRepartidorId = "repartidor-otro"
        )
        val detalle = otro.obtenerDetallePedido(id, RolUsuario.REPARTIDOR) as AppResult.Success
        assertNull(detalle.data.ubicacionEntrega)
    }

    // --- Detalle del repartidor ---

    @Test
    fun detalle_del_repartidor_en_camino_trae_mapa_y_enlace() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val id = crearYAvanzar(repository, EstadoPedido.EN_CAMINO)
        val holder = DetallePedidoStateHolder(ObtenerDetallePedidoUseCase(repository), scope = holderScope())

        holder.onEvent(DetallePedidoEvent.Abrir(id, RolUsuario.REPARTIDOR))
        advanceUntilIdle()

        val mapa = assertNotNull(holder.state.value.mapaRepartidor)
        assertEquals(pampas, mapa.destino)
        assertEquals("https://www.google.com/maps/dir/?api=1&destination=-12.398800,-74.870200", mapa.enlaceRuta)

        holder.onEvent(DetallePedidoEvent.Cerrar)
        assertNull(holder.state.value.mapaRepartidor)
    }

    @Test
    fun sin_mapa_si_no_esta_en_camino_no_es_repartidor_o_no_hay_punto() = runTest {
        val repository = FakeOrderRepository(operationDelayMillis = 0L)
        val listo = crearYAvanzar(repository, EstadoPedido.LISTO_ENTREGA)
        val holder = DetallePedidoStateHolder(ObtenerDetallePedidoUseCase(repository), scope = holderScope())

        holder.onEvent(DetallePedidoEvent.Abrir(listo, RolUsuario.ADMIN))
        advanceUntilIdle()
        assertNull(holder.state.value.mapaRepartidor)

        repository.changeStatus(listo, EstadoPedido.EN_CAMINO)
        holder.onEvent(DetallePedidoEvent.Abrir(listo, RolUsuario.ADMIN))
        advanceUntilIdle()
        assertNull(holder.state.value.mapaRepartidor)

        val sinPunto = crearYAvanzar(repository, EstadoPedido.EN_CAMINO, ubicacion = null)
        holder.onEvent(DetallePedidoEvent.Abrir(sinPunto, RolUsuario.REPARTIDOR))
        advanceUntilIdle()
        assertTrue(holder.state.value.detalleState is UiState.Success)
        assertNull(holder.state.value.mapaRepartidor)
    }

    // --- Cliente ---

    @Test
    fun cliente_marca_el_punto_y_se_guarda_al_confirmar() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val cliente = clienteHolder(orders)
        cliente.onEvent(ClienteScreenEvent.AddProduct("pollo-cuarto"))
        advanceUntilIdle()
        cliente.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Av. Tayacaja 456, Pampas"))

        cliente.onEvent(ClienteScreenEvent.MostrarMapaEntrega)
        assertTrue(cliente.state.value.mapaVisible)
        cliente.onEvent(ClienteScreenEvent.MarcarUbicacion(pampas))
        assertEquals(pampas, cliente.state.value.ubicacionEntrega)

        cliente.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        val id = orders.currentOrders().single().id
        assertEquals(pampas, orders.datosEntregaGuardados(id)?.ubicacion)
        assertNull(cliente.state.value.ubicacionEntrega)
        assertFalse(cliente.state.value.mapaVisible)
        cliente.clearPrivateState()
    }

    @Test
    fun cliente_no_guarda_un_pin_fuera_de_rango() = runTest {
        val cliente = clienteHolder(FakeOrderRepository(operationDelayMillis = 0L))
        cliente.onEvent(ClienteScreenEvent.MarcarUbicacion(UbicacionEntrega(0.0, 300.0)))
        advanceUntilIdle()
        assertNull(cliente.state.value.ubicacionEntrega)
        cliente.clearPrivateState()
    }

    @Test
    fun usar_mi_ubicacion_actual_marca_el_punto() = runTest {
        val cliente = clienteHolder(FakeOrderRepository(operationDelayMillis = 0L))
        cliente.onEvent(ClienteScreenEvent.UbicacionActualSolicitada)
        assertTrue(cliente.state.value.buscandoUbicacion)

        cliente.onEvent(ClienteScreenEvent.UbicacionActualRecibida(ResultadoUbicacion.Obtenida(pampas)))
        assertFalse(cliente.state.value.buscandoUbicacion)
        assertEquals(pampas, cliente.state.value.ubicacionEntrega)
        assertTrue(cliente.state.value.mapaVisible)

        cliente.onEvent(ClienteScreenEvent.QuitarUbicacion)
        assertNull(cliente.state.value.ubicacionEntrega)
        cliente.clearPrivateState()
    }

    @Test
    fun permiso_denegado_permite_registrar_solo_con_la_direccion() = runTest {
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val cliente = clienteHolder(orders)
        cliente.onEvent(ClienteScreenEvent.AddProduct("pollo-cuarto"))
        advanceUntilIdle()
        cliente.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Av. Tayacaja 456, Pampas"))

        cliente.onEvent(ClienteScreenEvent.UbicacionActualSolicitada)
        cliente.onEvent(ClienteScreenEvent.UbicacionActualRecibida(ResultadoUbicacion.PermisoDenegado))
        advanceUntilIdle()
        assertFalse(cliente.state.value.buscandoUbicacion)
        assertNull(cliente.state.value.ubicacionEntrega)

        cliente.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        val privado = assertNotNull(orders.datosEntregaGuardados(orders.currentOrders().single().id))
        assertEquals("Av. Tayacaja 456, Pampas", privado.direccion)
        assertNull(privado.ubicacion)
        cliente.clearPrivateState()
    }

    // --- Helpers ---

    private fun kotlinx.coroutines.test.TestScope.clienteHolder(orders: FakeOrderRepository): ClienteStateHolder {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        return ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orders),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orders),
            scope = holderScope(),
            loadDelayMillis = 0L,
            // Sesion del cliente demo (cliente@demo.local).
            obtenerUsuarioActualId = ObtenerUsuarioActualIdUseCase(FakeAuthRepository(initialUserId = "cliente-demo"))
        )
    }

    private suspend fun crearYAvanzar(
        repository: FakeOrderRepository,
        hasta: EstadoPedido,
        ubicacion: UbicacionEntrega? = pampas
    ): String {
        val creado = repository.createOrder(nuevoPedido(ubicacion)) as AppResult.Success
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

    private fun nuevoPedido(ubicacion: UbicacionEntrega?) = Pedido(
        id = "",
        clienteId = "cliente-demo",
        telefonoEntrega = "999888777",
        direccionEntrega = "Jr. Las Brasas 456",
        referenciaEntrega = "Puerta azul",
        ubicacionEntrega = ubicacion,
        metodoPago = MetodoPagoPedido.EFECTIVO,
        observaciones = "",
        detalles = listOf(DetallePedido("p1", "Pollo 1/4", 1, 1800L)),
        totalCentimos = 1800L,
        estado = EstadoPedido.RECIBIDO
    )

    private fun producto() = Producto(
        id = "p1",
        nombre = "Pollo 1/4",
        descripcion = "",
        precioCentimos = 1800L,
        categoria = "Pollos",
        disponible = true
    )
}
