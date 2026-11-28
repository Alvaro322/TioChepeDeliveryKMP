package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.repository.ProductRepository

class AgregarProductoUseCase(
    private val productRepository: ProductRepository,
    private val agregarProductoAlCarrito: AgregarProductoAlCarritoUseCase = AgregarProductoAlCarritoUseCase(),
    private val cambiarCantidadCarrito: CambiarCantidadCarritoUseCase = CambiarCantidadCarritoUseCase()
) {
    suspend operator fun invoke(carrito: List<ItemCarrito>, productId: String): AppResult<List<ItemCarrito>> {
        return when (val productResult = productRepository.getProduct(productId)) {
            is AppResult.Failure -> productResult
            is AppResult.Success -> {
                val producto = productResult.data
                if (!producto.disponible) return AppResult.Failure(AppError.ProductUnavailable)
                val existing = carrito.firstOrNull { it.producto.id == producto.id }
                if (existing == null) {
                    agregarProductoAlCarrito(carrito, producto)
                } else {
                    cambiarCantidadCarrito(carrito, producto.id, existing.cantidad + 1)
                }
            }
        }
    }
}