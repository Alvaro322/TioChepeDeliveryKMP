package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.Producto

class AgregarProductoAlCarritoUseCase {
    operator fun invoke(carrito: List<ItemCarrito>, producto: Producto): AppResult<List<ItemCarrito>> {
        if (!producto.disponible) {
            return AppResult.Failure(AppError.ProductUnavailable)
        }

        val alreadyExists = carrito.any { it.producto.id == producto.id }
        if (alreadyExists) {
            return AppResult.Failure(AppError.DuplicateProduct)
        }

        return AppResult.Success(carrito + ItemCarrito(producto = producto, cantidad = 1))
    }
}
