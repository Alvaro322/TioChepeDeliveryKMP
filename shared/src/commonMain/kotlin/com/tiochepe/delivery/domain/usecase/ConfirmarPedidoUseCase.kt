package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.repository.ProductRepository

class ConfirmarPedidoUseCase(
    private val orderRepository: OrderRepository,
    private val productRepository: ProductRepository? = null,
    private val calcularTotalPedido: CalcularTotalPedidoUseCase = CalcularTotalPedidoUseCase(),
    private val crearPedidoLocal: CrearPedidoLocalUseCase = CrearPedidoLocalUseCase()
) {
    suspend operator fun invoke(
        carrito: List<ItemCarrito>,
        clienteId: String,
        solicitudId: String,
        direccionEntrega: String = "Direcci\u00F3n pendiente",
        referenciaEntrega: String = "Sin referencia",
        metodoPago: String = MetodoPagoPedido.EFECTIVO,
        observacionCliente: String = "",
        ubicacionEntrega: UbicacionEntrega? = null
    ): AppResult<Pedido> {
        val validatedCart = when (val result = validateCartAgainstOfficialProducts(carrito)) {
            is AppResult.Failure -> return result
            is AppResult.Success -> result.data
        }
        return when (
            val draft = crearPedidoLocal(
                carrito = validatedCart,
                clienteId = clienteId,
                solicitudId = solicitudId,
                direccionEntrega = direccionEntrega,
                referenciaEntrega = referenciaEntrega,
                metodoPago = metodoPago,
                observacionCliente = observacionCliente,
                ubicacionEntrega = ubicacionEntrega
            )
        ) {
            is AppResult.Failure -> draft
            is AppResult.Success -> orderRepository.createOrder(draft.data)
        }
    }

    private suspend fun validateCartAgainstOfficialProducts(carrito: List<ItemCarrito>): AppResult<List<ItemCarrito>> {
        if (carrito.any { item -> item.cantidad <= 0 }) {
            return AppResult.Failure(AppError.InvalidQuantity)
        }
        val repository = productRepository ?: return AppResult.Success(carrito)
        val officialCart = mutableListOf<ItemCarrito>()
        for (item in carrito) {
            when (val product = repository.getProduct(item.producto.id)) {
                is AppResult.Failure -> return product
                is AppResult.Success -> {
                    if (!product.data.disponible) return AppResult.Failure(AppError.ProductUnavailable)
                    officialCart += ItemCarrito(product.data, item.cantidad)
                }
            }
        }
        if (calcularTotalPedido(carrito) != calcularTotalPedido(officialCart)) {
            return AppResult.Failure(AppError.Validation("Los precios cambiaron. Actualiza el catálogo y vuelve a intentarlo."))
        }
        return AppResult.Success(officialCart)
    }
}
