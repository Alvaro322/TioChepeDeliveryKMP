package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.ItemCarrito

class CalcularTotalPedidoUseCase(
    private val deliveryCentimos: Long = 300L,
    private val calcularSubtotal: CalcularSubtotalCarritoUseCase = CalcularSubtotalCarritoUseCase()
) {
    operator fun invoke(carrito: List<ItemCarrito>): Long {
        if (carrito.isEmpty()) return 0L
        return calcularSubtotal(carrito) + deliveryCentimos
    }
}
