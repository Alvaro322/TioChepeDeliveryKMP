package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.repository.ProductRepository
import kotlinx.coroutines.flow.first

class CargarCatalogoUseCase(private val productRepository: ProductRepository) {
    suspend operator fun invoke(): AppResult<List<Producto>> = productRepository.observeCatalog().first()
}