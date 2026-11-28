package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Producto
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    /** Catalogo para clientes: solo productos disponibles. */
    fun observeCatalog(): Flow<AppResult<List<Producto>>>

    /** Todos los productos (disponibles y no disponibles), para el admin. */
    fun observeAllProducts(): Flow<AppResult<List<Producto>>>

    suspend fun getProduct(productId: String): AppResult<Producto>

    /** Crea el producto ignorando [Producto.id]; devuelve el producto con el id asignado. */
    suspend fun createProduct(producto: Producto): AppResult<Producto>

    suspend fun updateProduct(producto: Producto): AppResult<Unit>

    suspend fun setAvailability(productId: String, available: Boolean): AppResult<Unit>

    suspend fun deleteProduct(productId: String): AppResult<Unit>
}
