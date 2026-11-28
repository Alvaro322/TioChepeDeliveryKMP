package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.repository.ProductRepository

/** Crea el producto si no tiene id; si lo tiene, lo edita. Valida antes de escribir. */
class GuardarProductoUseCase(
    private val productRepository: ProductRepository,
    private val validarProducto: ValidarProductoUseCase = ValidarProductoUseCase()
) {
    suspend operator fun invoke(producto: Producto): AppResult<Producto> {
        val limpio = producto.copy(
            nombre = producto.nombre.trim(),
            descripcion = producto.descripcion.trim(),
            categoria = producto.categoria.trim()
        )
        val errores = validarProducto(limpio)
        errores.primerMensaje()?.let { return AppResult.Failure(AppError.Validation(it)) }

        return if (limpio.id.isBlank()) {
            productRepository.createProduct(limpio.copy(id = ""))
        } else {
            when (val result = productRepository.updateProduct(limpio)) {
                is AppResult.Failure -> result
                is AppResult.Success -> AppResult.Success(limpio)
            }
        }
    }
}
