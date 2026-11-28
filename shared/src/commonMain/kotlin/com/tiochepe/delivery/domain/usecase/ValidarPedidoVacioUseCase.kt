package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ItemCarrito

class ValidarPedidoVacioUseCase {
    operator fun invoke(carrito: List<ItemCarrito>): AppResult<Unit> {
        return if (carrito.isEmpty()) {
            AppResult.Failure(AppError.EmptyOrder)
        } else {
            AppResult.Success(Unit)
        }
    }
}
