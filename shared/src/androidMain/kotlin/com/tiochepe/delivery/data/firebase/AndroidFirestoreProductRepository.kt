package com.tiochepe.delivery.data.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class AndroidFirestoreProductRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ProductRepository {
    override fun observeCatalog(): Flow<AppResult<List<Producto>>> = flow {
        emit(loadAvailableProducts())
    }

    override suspend fun getProduct(productId: String): AppResult<Producto> = try {
        val snapshot = firestore.collection(PRODUCTS_COLLECTION).document(productId).get().awaitTask()
        if (!snapshot.exists()) return AppResult.Failure(AppError.NotFound("producto"))

        val product = snapshot.toProduct(productId) ?: return AppResult.Failure(AppError.NotFound("producto"))
        if (!product.disponible) AppResult.Failure(AppError.ProductUnavailable) else AppResult.Success(product)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun setAvailability(productId: String, available: Boolean): AppResult<Unit> {
        return AppResult.Failure(AppError.PermissionDenied)
    }

    private suspend fun loadAvailableProducts(): AppResult<List<Producto>> = try {
        val snapshot = firestore.collection(PRODUCTS_COLLECTION)
            .whereEqualTo(FIELD_DISPONIBLE, true)
            .get()
            .awaitTask()
        val products = snapshot.documents
            .mapNotNull { document -> document.toProduct(document.id) }
            .filter { product -> product.disponible }
            .sortedBy { product -> product.nombre }
        AppResult.Success(products)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toProduct(productId: String): Producto? {
        val nombre = getString(FIELD_NOMBRE)?.takeIf { it.isNotBlank() } ?: return null
        val precioCentimos = normalizeFirestoreCentimos(getLong(FIELD_PRECIO_CENTIMOS) ?: return null)
        return Producto(
            id = productId,
            nombre = nombre,
            descripcion = getString(FIELD_DESCRIPCION).orEmpty(),
            precioCentimos = precioCentimos,
            categoria = getString(FIELD_CATEGORIA_ID).orEmpty(),
            disponible = getBoolean(FIELD_DISPONIBLE) == true
        )
    }

    private companion object {
        const val PRODUCTS_COLLECTION = "productos"
        const val FIELD_NOMBRE = "nombre"
        const val FIELD_DESCRIPCION = "descripcion"
        const val FIELD_PRECIO_CENTIMOS = "precioCentimos"
        const val FIELD_CATEGORIA_ID = "categoriaId"
        const val FIELD_DISPONIBLE = "disponible"
    }
}

private fun normalizeFirestoreCentimos(value: Long): Long {
    return if (value in 1L..99L) value * 100L else value
}
