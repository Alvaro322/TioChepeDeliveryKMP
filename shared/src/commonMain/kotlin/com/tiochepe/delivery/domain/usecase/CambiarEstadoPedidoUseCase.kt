package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.repository.OrderRepository

class CambiarEstadoPedidoUseCase(private val orderRepository: OrderRepository) {
    suspend operator fun invoke(orderId: String, nextStatus: EstadoPedido): AppResult<Unit> {
        return orderRepository.changeStatus(orderId, nextStatus)
    }
}