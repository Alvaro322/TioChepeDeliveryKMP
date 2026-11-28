package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Producto
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    fun observeCatalog(): Flow<AppResult<List<Producto>>>

    suspend fun getProduct(productId: String): AppResult<Producto>

    suspend fun setAvailability(productId: String, available: Boolean): AppResult<Unit>
}
