package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.Producto
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CarritoUseCaseTest {
    private val pollo = Producto(
        id = "pollo-cuarto",
        nombre = "1/4 Pollo a la Brasa",
        descripcion = "Con papas fritas, ensalada y cremas",
        precioCentimos = 1500L,
        categoria = "Pollos",
        disponible = true
    )

    private val gaseosa = Producto(
        id = "gaseosa-15",
        nombre = "Gaseosa 1.5 L",
        descripcion = "Bebida familiar",
        precioCentimos = 800L,
        categoria = "Bebidas",
        disponible = true
    )

    @Test
    fun calcula_subtotales_en_centimos() {
        val carrito = listOf(
            ItemCarrito(producto = pollo, cantidad = 2),
            ItemCarrito(producto = gaseosa, cantidad = 1)
        )

        val subtotal = CalcularSubtotalCarritoUseCase()(carrito)
        val total = CalcularTotalPedidoUseCase(deliveryCentimos = 300L)(carrito)

        assertEquals(3800L, subtotal)
        assertEquals(4100L, total)
    }

    @Test
    fun rechaza_cantidades_invalidas() {
        val carrito = listOf(ItemCarrito(producto = pollo, cantidad = 1))
        val result = CambiarCantidadCarritoUseCase()(carrito, productoId = pollo.id, cantidad = 0)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.InvalidQuantity, result.error)
    }

    @Test
    fun rechaza_pedido_vacio() {
        val result = ValidarPedidoVacioUseCase()(emptyList())

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.EmptyOrder, result.error)
    }

    @Test
    fun rechaza_producto_duplicado_en_carrito() {
        val carrito = listOf(ItemCarrito(producto = pollo, cantidad = 1))
        val result = AgregarProductoAlCarritoUseCase()(carrito, pollo)

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.DuplicateProduct, result.error)
    }

    @Test
    fun acepta_transicion_de_estado_valida() {
        val result = ValidarTransicionEstadoUseCase()(
            actual = EstadoPedido.RECIBIDO,
            siguiente = EstadoPedido.CONFIRMADO
        )

        assertTrue(result is AppResult.Success)
    }

    @Test
    fun rechaza_transicion_de_estado_invalida() {
        val result = ValidarTransicionEstadoUseCase()(
            actual = EstadoPedido.RECIBIDO,
            siguiente = EstadoPedido.ENTREGADO
        )

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.InvalidTransition, result.error)
    }

    @Test
    fun permite_cancelar_pedido_recibido() {
        val result = ValidarTransicionEstadoUseCase()(
            actual = EstadoPedido.RECIBIDO,
            siguiente = EstadoPedido.CANCELADO
        )

        assertTrue(result is AppResult.Success)
    }

    @Test
    fun rechaza_cancelar_pedido_confirmado_igual_que_firestore_rules() {
        val result = ValidarTransicionEstadoUseCase()(
            actual = EstadoPedido.CONFIRMADO,
            siguiente = EstadoPedido.CANCELADO
        )

        assertTrue(result is AppResult.Failure)
        assertEquals(AppError.InvalidTransition, result.error)
    }
}
