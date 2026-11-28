package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.ItemCarrito

class CalcularSubtotalCarritoUseCase {
    operator fun invoke(carrito: List<ItemCarrito>): Long {
        return carrito.sumOf { item -> item.producto.precioCentimos * item.cantidad }
    }
}
