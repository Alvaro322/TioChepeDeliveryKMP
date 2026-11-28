package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.repository.OrderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ConsultarPedidosPorRolUseCase(private val orderRepository: OrderRepository) {
    suspend operator fun invoke(role: RolUsuario): AppResult<List<Pedido>> {
        return if (role == RolUsuario.CLIENTE) {
            orderRepository.observeMyOrders().first()
        } else {
            orderRepository.observeOrdersForRole(role).first()
        }
    }

    /** Flujo en tiempo real: emite cada vez que cambian los pedidos visibles para el rol. */
    fun observar(role: RolUsuario): Flow<AppResult<List<Pedido>>> {
        return if (role == RolUsuario.CLIENTE) {
            orderRepository.observeMyOrders()
        } else {
            orderRepository.observeOrdersForRole(role)
        }
    }
}