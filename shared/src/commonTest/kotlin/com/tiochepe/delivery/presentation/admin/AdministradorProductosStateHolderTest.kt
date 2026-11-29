package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.usecase.CambiarDisponibilidadProductoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarProductosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.EliminarProductoUseCase
import com.tiochepe.delivery.domain.usecase.GuardarProductoUseCase
import com.tiochepe.delivery.domain.usecase.ValidarProductoUseCase
import com.tiochepe.delivery.presentation.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AdministradorProductosStateHolderTest {

    @Test
    fun load_muestra_todos_los_productos_incluidos_no_disponibles() = runTest {
        val agotado = FakeData.productos.first().copy(disponible = false)
        val products = FakeProductRepository(
            initialProducts = listOf(agotado) + FakeData.productos.drop(1),
            operationDelayMillis = 0L
        )
        val holder = holder(scope = this, products = products)

        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        val productosState = holder.state.value.productosState
        assertTrue(productosState is UiState.Success)
        assertEquals(FakeData.productos.size, productosState.data.size)
        assertTrue(productosState.data.any { it.id == agotado.id && !it.disponible })
        assertFalse(holder.state.value.isBusy)
    }

    @Test
    fun error_al_cargar_productos_es_recuperable() = runTest {
        val products = FakeProductRepository(
            initialFailureMode = FakeFailureMode.NO_CONNECTION,
            operationDelayMillis = 0L
        )
        val holder = holder(scope = this, products = products)
        collectMessages(holder)

        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        val productosState = holder.state.value.productosState
        assertTrue(productosState is UiState.Error)
        assertEquals(AppError.NoConnection, productosState.error)
        assertTrue(productosState.canRetry)
    }

    @Test
    fun crear_producto_convierte_soles_a_centimos() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)
        val messages = collectMessages(holder)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        holder.onEvent(AdministradorScreenEvent.NuevoProducto)
        holder.onEvent(AdministradorScreenEvent.CambiarNombre("Chicha morada"))
        holder.onEvent(AdministradorScreenEvent.CambiarDescripcion("Jarra 1 L"))
        holder.onEvent(AdministradorScreenEvent.CambiarPrecio("18.50"))
        holder.onEvent(AdministradorScreenEvent.CambiarCategoria("Bebidas"))
        holder.onEvent(AdministradorScreenEvent.GuardarProducto)
        advanceUntilIdle()

        val creado = products.currentProducts().first { it.nombre == "Chicha morada" }
        assertEquals(1850L, creado.precioCentimos)
        assertEquals("Bebidas", creado.categoria)
        assertTrue(creado.disponible)
        assertNull(holder.state.value.formulario)
        assertFalse(holder.state.value.guardandoProducto)
        val lista = holder.state.value.productosState as UiState.Success
        assertTrue(lista.data.any { it.id == creado.id && it.precioTexto == "S/ 18.50" })
        assertEquals("Producto creado.", messages.last())
    }

    @Test
    fun formulario_invalido_muestra_errores_y_no_guarda() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()

        holder.onEvent(AdministradorScreenEvent.NuevoProducto)
        holder.onEvent(AdministradorScreenEvent.CambiarPrecio("abc"))
        holder.onEvent(AdministradorScreenEvent.GuardarProducto)
        advanceUntilIdle()

        val formulario = assertNotNull(holder.state.value.formulario)
        assertEquals(ValidarProductoUseCase.MENSAJE_NOMBRE, formulario.errorNombre)
        assertEquals(AdministradorStateHolder.MENSAJE_PRECIO_INVALIDO, formulario.errorPrecio)
        assertEquals(ValidarProductoUseCase.MENSAJE_CATEGORIA, formulario.errorCategoria)
        assertEquals(FakeData.productos.size, products.currentProducts().size)

        holder.onEvent(AdministradorScreenEvent.CambiarPrecio("0.50"))
        holder.onEvent(AdministradorScreenEvent.GuardarProducto)
        assertEquals(ValidarProductoUseCase.MENSAJE_PRECIO, holder.state.value.formulario?.errorPrecio)

        holder.onEvent(AdministradorScreenEvent.CambiarNombre("Algo"))
        assertNull(holder.state.value.formulario?.errorNombre)
    }

    @Test
    fun editar_producto_carga_precio_en_soles_y_guarda_cambios() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)
        val messages = collectMessages(holder)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()
        val original = FakeData.productos.first()

        holder.onEvent(AdministradorScreenEvent.EditarProducto(original.id))
        val formulario = assertNotNull(holder.state.value.formulario)
        assertTrue(formulario.esEdicion)
        assertEquals("15.00", formulario.precioTexto)
        assertEquals(original.nombre, formulario.nombre)

        holder.onEvent(AdministradorScreenEvent.CambiarPrecio("16,9"))
        holder.onEvent(AdministradorScreenEvent.GuardarProducto)
        advanceUntilIdle()

        val editado = products.currentProducts().first { it.id == original.id }
        assertEquals(1690L, editado.precioCentimos)
        assertEquals(original.nombre, editado.nombre)
        assertEquals(FakeData.productos.size, products.currentProducts().size)
        assertEquals("Producto actualizado.", messages.last())
    }

    @Test
    fun cancelar_formulario_lo_cierra_sin_guardar() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)

        holder.onEvent(AdministradorScreenEvent.NuevoProducto)
        holder.onEvent(AdministradorScreenEvent.CambiarNombre("Temporal"))
        holder.onEvent(AdministradorScreenEvent.CancelarFormulario)
        advanceUntilIdle()

        assertNull(holder.state.value.formulario)
        assertEquals(FakeData.productos.size, products.currentProducts().size)
    }

    @Test
    fun switch_disponible_actualiza_repositorio_lista_y_catalogo() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()
        val producto = FakeData.productos.first()

        holder.onEvent(AdministradorScreenEvent.CambiarDisponible(producto.id, false))
        advanceUntilIdle()

        assertFalse(products.currentProducts().first { it.id == producto.id }.disponible)
        val lista = holder.state.value.productosState as UiState.Success
        assertFalse(lista.data.first { it.id == producto.id }.disponible)
        val catalogoCliente = products.observeCatalog().first() as AppResult.Success
        assertFalse(catalogoCliente.data.any { it.id == producto.id })
    }

    @Test
    fun error_de_permiso_al_cambiar_disponible_muestra_mensaje() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)
        val messages = collectMessages(holder)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()
        products.setFailureMode(FakeFailureMode.PERMISSION_DENIED)

        holder.onEvent(AdministradorScreenEvent.CambiarDisponible(FakeData.productos.first().id, false))
        advanceUntilIdle()

        assertTrue(products.currentProducts().first().disponible)
        assertEquals(AppError.PermissionDenied.toUserMessage(), messages.last())
        assertFalse(holder.state.value.guardandoProducto)
    }

    @Test
    fun eliminar_requiere_confirmacion() = runTest {
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val holder = holder(scope = this, products = products)
        val messages = collectMessages(holder)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()
        val producto = FakeData.productos.first()

        holder.onEvent(AdministradorScreenEvent.SolicitarEliminar(producto.id))
        assertEquals(producto.id, holder.state.value.productoPorEliminar?.id)

        holder.onEvent(AdministradorScreenEvent.CancelarEliminar)
        advanceUntilIdle()
        assertNull(holder.state.value.productoPorEliminar)
        assertTrue(products.currentProducts().any { it.id == producto.id })

        holder.onEvent(AdministradorScreenEvent.SolicitarEliminar(producto.id))
        holder.onEvent(AdministradorScreenEvent.ConfirmarEliminar)
        advanceUntilIdle()

        assertFalse(products.currentProducts().any { it.id == producto.id })
        val lista = holder.state.value.productosState as UiState.Success
        assertFalse(lista.data.any { it.id == producto.id })
        assertEquals("Producto eliminado.", messages.last())
    }

    @Test
    fun clear_private_state_limpia_formulario_y_lista() = runTest {
        val holder = holder(scope = this)
        holder.onEvent(AdministradorScreenEvent.Load)
        advanceUntilIdle()
        holder.onEvent(AdministradorScreenEvent.NuevoProducto)

        holder.clearPrivateState()

        assertEquals(AdministradorScreenState(), holder.state.value)
        holder.onEvent(AdministradorScreenEvent.EditarProducto(FakeData.productos.first().id))
        assertNull(holder.state.value.formulario)
    }

    private fun TestScope.collectMessages(holder: AdministradorStateHolder): MutableList<String> {
        val messages = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is AdministradorScreenEffect.ShowMessage) messages += effect.message
            }
        }
        return messages
    }

    private fun holder(
        scope: CoroutineScope,
        products: FakeProductRepository = FakeProductRepository(operationDelayMillis = 0L),
        orders: FakeOrderRepository = FakeOrderRepository(operationDelayMillis = 0L)
    ): AdministradorStateHolder = AdministradorStateHolder(
        consultarResumen = ConsultarResumenAdministradorUseCase(products, orders),
        consultarPedidosAdmin = ConsultarPedidosAdminUseCase(orders),
        consultarProductos = ConsultarProductosAdminUseCase(products),
        guardarProducto = GuardarProductoUseCase(products),
        cambiarDisponibilidad = CambiarDisponibilidadProductoUseCase(products),
        eliminarProducto = EliminarProductoUseCase(products),
        scope = scope,
        loadDelayMillis = 0L
    )
}
