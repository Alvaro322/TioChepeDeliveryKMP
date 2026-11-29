package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.repository.OrderRepository

/** Trae items e historial de un pedido solo cuando el usuario abre su detalle. */
class ObtenerDetallePedidoUseCase(private val orderRepository: OrderRepository) {
    suspend operator fun invoke(orderId: String, rol: RolUsuario): AppResult<Pedido> {
        if (orderId.isBlank()) return AppResult.Failure(AppError.NotFound("pedido"))
        return orderRepository.obtenerDetallePedido(orderId, rol)
    }
}
