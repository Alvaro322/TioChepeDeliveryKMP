package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeFailureMode
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.presentation.common.asSolesInput
import com.tiochepe.delivery.presentation.common.solesACentimosOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProductoAdminUseCaseTest {
    private val nuevo = Producto(
        id = "",
        nombre = "Chicha morada",
        descripcion = "Jarra de 1 litro",
        precioCentimos = 1250L,
        categoria = "Bebidas",
        disponible = true
    )

    @Test
    fun validar_producto_correcto_no_tiene_errores() {
        assertTrue(ValidarProductoUseCase()(nuevo).esValido)
    }

    @Test
    fun validar_exige_nombre_categoria_y_precio_minimo() {
        val errores = ValidarProductoUseCase()(nuevo.copy(nombre = "  ", categoria = "", precioCentimos = 0L))

        assertFalse(errores.esValido)
        assertEquals(ValidarProductoUseCase.MENSAJE_NOMBRE, errores.nombre)
        assertEquals(ValidarProductoUseCase.MENSAJE_PRECIO, errores.precio)
        assertEquals(ValidarProductoUseCase.MENSAJE_CATEGORIA, errores.categoria)
    }

    @Test
    fun validar_rechaza_precio_negativo_y_menor_a_un_sol() {
        val validar = ValidarProductoUseCase()
        assertEquals(ValidarProductoUseCase.MENSAJE_PRECIO, validar(nuevo.copy(precioCentimos = -100L)).precio)
        assertEquals(ValidarProductoUseCase.MENSAJE_PRECIO, validar(nuevo.copy(precioCentimos = 99L)).precio)
        assertNull(validar(nuevo.copy(precioCentimos = 100L)).precio)
    }

    @Test
    fun soles_a_centimos() {
        assertEquals(1850L, "18.50".solesACentimosOrNull())
        assertEquals(1850L, "18,5".solesACentimosOrNull())
        assertEquals(1800L, "18".solesACentimosOrNull())
        assertEquals(5L, "0.05".solesACentimosOrNull())
        assertEquals(1850L, " S/ 18.50 ".solesACentimosOrNull())
        assertNull("".solesACentimosOrNull())
        assertNull("abc".solesACentimosOrNull())
        assertNull("-5".solesACentimosOrNull())
        assertNull("18.505".solesACentimosOrNull())
        assertNull("18.".solesACentimosOrNull())
        assertEquals("18.50", 1850L.asSolesInput())
        assertEquals("0.05", 5L.asSolesInput())
    }

    @Test
    fun guardar_sin_id_crea_producto_con_datos_limpios() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)

        val result = GuardarProductoUseCase(repository)(nuevo.copy(nombre = "  Chicha morada  ", categoria = " Bebidas "))

        assertTrue(result is AppResult.Success)
        assertTrue(result.data.id.isNotBlank())
        assertEquals("Chicha morada", result.data.nombre)
        assertEquals("Bebidas", result.data.categoria)
        assertEquals(FakeData.productos.size + 1, repository.currentProducts().size)
        assertTrue(repository.currentProducts().any { it.id == result.data.id && it.precioCentimos == 1250L })
    }

    @Test
    fun guardar_con_id_edita_producto_existente() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)
        val existente = FakeData.productos.first()

        val result = GuardarProductoUseCase(repository)(existente.copy(nombre = "Pollo editado", precioCentimos = 2990L))

        assertTrue(result is AppResult.Success)
        val guardado = repository.currentProducts().first { it.id == existente.id }
        assertEquals("Pollo editado", guardado.nombre)
        assertEquals(2990L, guardado.precioCentimos)
        assertEquals(FakeData.productos.size, repository.currentProducts().size)
    }

    @Test
    fun guardar_invalido_no_escribe_en_repositorio() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)

        val result = GuardarProductoUseCase(repository)(nuevo.copy(categoria = ""))

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.Validation(ValidarProductoUseCase.MENSAJE_CATEGORIA), result.error)
        assertEquals(FakeData.productos.size, repository.currentProducts().size)
    }

    @Test
    fun editar_producto_inexistente_devuelve_not_found() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)

        val result = GuardarProductoUseCase(repository)(nuevo.copy(id = "no-existe"))

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.NotFound("producto"), result.error)
    }

    @Test
    fun guardar_propaga_error_de_permiso() = runTest {
        val repository = FakeProductRepository(
            initialFailureMode = FakeFailureMode.PERMISSION_DENIED,
            operationDelayMillis = 0L
        )

        val result = GuardarProductoUseCase(repository)(nuevo)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.PermissionDenied, result.error)
    }

    @Test
    fun cambiar_disponibilidad_oculta_producto_del_catalogo_pero_no_del_admin() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)
        val producto = FakeData.productos.first()

        val result = CambiarDisponibilidadProductoUseCase(repository)(producto.id, false)

        assertTrue(result is AppResult.Success)
        val catalogo = repository.observeCatalog().first() as AppResult.Success
        assertFalse(catalogo.data.any { it.id == producto.id })
        val admin = ConsultarProductosAdminUseCase(repository)() as AppResult.Success
        assertEquals(false, admin.data.first { it.id == producto.id }.disponible)
    }

    @Test
    fun cambiar_disponibilidad_con_id_vacio_falla() = runTest {
        val result = CambiarDisponibilidadProductoUseCase(FakeProductRepository(operationDelayMillis = 0L))("", true)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.NotFound("producto"), result.error)
    }

    @Test
    fun eliminar_borra_producto_y_falla_si_no_existe() = runTest {
        val repository = FakeProductRepository(operationDelayMillis = 0L)
        val eliminar = EliminarProductoUseCase(repository)
        val producto = FakeData.productos.first()

        assertTrue(eliminar(producto.id) is AppResult.Success)
        assertFalse(repository.currentProducts().any { it.id == producto.id })

        val repetido = eliminar(producto.id)
        assertTrue(repetido is AppResult.Failure)
        assertEquals(AppError.NotFound("producto"), repetido.error)
    }

    @Test
    fun consultar_productos_admin_incluye_no_disponibles_ordenados() = runTest {
        val agotado = FakeData.productos.first().copy(disponible = false)
        val repository = FakeProductRepository(
            initialProducts = listOf(FakeData.productos[1], agotado),
            operationDelayMillis = 0L
        )

        val result = ConsultarProductosAdminUseCase(repository)()

        assertTrue(result is AppResult.Success)
        assertEquals(listOf(agotado, FakeData.productos[1]).sortedBy { it.nombre }, result.data)
    }

    @Test
    fun consultar_productos_admin_propaga_error() = runTest {
        val repository = FakeProductRepository(
            initialFailureMode = FakeFailureMode.NO_CONNECTION,
            operationDelayMillis = 0L
        )

        val result = ConsultarProductosAdminUseCase(repository)()

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.NoConnection, result.error)
    }
}
