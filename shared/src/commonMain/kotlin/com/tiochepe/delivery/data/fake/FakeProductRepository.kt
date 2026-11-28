package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.repository.ProductRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class FakeProductRepository(
    initialProducts: List<Producto> = FakeData.productos,
    initialFailureMode: FakeFailureMode = FakeFailureMode.NONE,
    private val operationDelayMillis: Long = 250L
) : ProductRepository {
    constructor(
        initialResult: AppResult<List<Producto>>,
        operationDelayMillis: Long = 250L
    ) : this(
        initialProducts = (initialResult as? AppResult.Success)?.data.orEmpty(),
        initialFailureMode = if (initialResult is AppResult.Failure) initialResult.error.toFakeFailureMode() else FakeFailureMode.NONE,
        operationDelayMillis = operationDelayMillis
    )

    private val catalog = MutableStateFlow(initialProducts)
    private val failureMode = MutableStateFlow(initialFailureMode)
    private var nextId = 0

    override fun observeCatalog(): Flow<AppResult<List<Producto>>> {
        return failureMode.map { mode ->
            mode.toAppError()?.let { AppResult.Failure(it) }
                ?: AppResult.Success(catalog.value.filter { product -> product.disponible }.sortedBy { product -> product.nombre })
        }
    }

    override fun observeAllProducts(): Flow<AppResult<List<Producto>>> {
        return combine(catalog, failureMode) { products, mode ->
            mode.toAppError()?.let { AppResult.Failure(it) }
                ?: AppResult.Success(products.sortedBy { product -> product.nombre })
        }
    }

    override suspend fun getProduct(productId: String): AppResult<Producto> {
        delay(operationDelayMillis)
        failureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        return catalog.value
            .firstOrNull { it.id == productId }
            ?.let { product ->
                if (product.disponible) AppResult.Success(product) else AppResult.Failure(AppError.ProductUnavailable)
            }
            ?: AppResult.Failure(AppError.NotFound("producto"))
    }

    override suspend fun setAvailability(productId: String, available: Boolean): AppResult<Unit> {
        delay(operationDelayMillis)
        failureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        var found = false
        catalog.value = catalog.value.map { product ->
            if (product.id == productId) {
                found = true
                product.copy(disponible = available)
            } else {
                product
            }
        }
        return if (found) AppResult.Success(Unit) else AppResult.Failure(AppError.NotFound("producto"))
    }

    override suspend fun createProduct(producto: Producto): AppResult<Producto> {
        delay(operationDelayMillis)
        failureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        var id: String
        do {
            nextId += 1
            id = "producto-$nextId"
        } while (catalog.value.any { it.id == id })
        val created = producto.copy(id = id)
        catalog.value = catalog.value + created
        return AppResult.Success(created)
    }

    override suspend fun updateProduct(producto: Producto): AppResult<Unit> {
        delay(operationDelayMillis)
        failureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        if (catalog.value.none { it.id == producto.id }) return AppResult.Failure(AppError.NotFound("producto"))
        catalog.value = catalog.value.map { product -> if (product.id == producto.id) producto else product }
        return AppResult.Success(Unit)
    }

    override suspend fun deleteProduct(productId: String): AppResult<Unit> {
        delay(operationDelayMillis)
        failureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        if (catalog.value.none { it.id == productId }) return AppResult.Failure(AppError.NotFound("producto"))
        catalog.value = catalog.value.filterNot { it.id == productId }
        return AppResult.Success(Unit)
    }

    fun currentProducts(): List<Producto> = catalog.value

    fun setFailureMode(mode: FakeFailureMode) {
        failureMode.value = mode
    }

    fun setCatalog(products: List<Producto>) {
        catalog.value = products
    }
}

private fun AppError.toFakeFailureMode(): FakeFailureMode = when (this) {
    AppError.NoConnection -> FakeFailureMode.NO_CONNECTION
    AppError.Timeout -> FakeFailureMode.TIMEOUT
    AppError.PermissionDenied -> FakeFailureMode.PERMISSION_DENIED
    else -> FakeFailureMode.SERVER_ERROR
}
