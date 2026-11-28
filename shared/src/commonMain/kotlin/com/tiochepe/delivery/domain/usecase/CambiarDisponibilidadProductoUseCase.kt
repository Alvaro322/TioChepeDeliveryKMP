package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.ProductRepository

class CambiarDisponibilidadProductoUseCase(private val productRepository: ProductRepository) {
    suspend operator fun invoke(productId: String, disponible: Boolean): AppResult<Unit> {
        if (productId.isBlank()) return AppResult.Failure(AppError.NotFound("producto"))
        return productRepository.setAvailability(productId, disponible)
    }
}
