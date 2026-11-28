package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ConsultarPedidosRecepcionUseCase(private val orderRepository: OrderRepository) {
    suspend operator fun invoke(): AppResult<List<Pedido>> {
        return orderRepository.observeOrdersForRole(RolUsuario.RECEPCION).first()
    }

    /** Flujo en tiempo real de la bandeja de recepcion. */
    fun observar(): Flow<AppResult<List<Pedido>>> {
        return orderRepository.observeOrdersForRole(RolUsuario.RECEPCION)
    }
}