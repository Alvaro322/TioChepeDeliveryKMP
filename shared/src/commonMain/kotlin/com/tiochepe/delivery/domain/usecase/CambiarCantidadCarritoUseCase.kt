package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ItemCarrito

class CambiarCantidadCarritoUseCase {
    operator fun invoke(
        carrito: List<ItemCarrito>,
        productoId: String,
        cantidad: Int
    ): AppResult<List<ItemCarrito>> {
        if (cantidad <= 0) {
            return AppResult.Failure(AppError.InvalidQuantity)
        }

        var found = false
        val updated = carrito.map { item ->
            if (item.producto.id == productoId) {
                found = true
                item.copy(cantidad = cantidad)
            } else {
                item
            }
        }

        return if (found) {
            AppResult.Success(updated)
        } else {
            AppResult.Failure(AppError.NotFound("producto"))
        }
    }
}
