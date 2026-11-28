package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.ProductRepository

/**
 * Borra el documento del producto. Los items de pedidos anteriores guardan su propia copia
 * de nombre y precio, asi que el historial no se pierde.
 */
class EliminarProductoUseCase(private val productRepository: ProductRepository) {
    suspend operator fun invoke(productId: String): AppResult<Unit> {
        if (productId.isBlank()) return AppResult.Failure(AppError.NotFound("producto"))
        return productRepository.deleteProduct(productId)
    }
}
