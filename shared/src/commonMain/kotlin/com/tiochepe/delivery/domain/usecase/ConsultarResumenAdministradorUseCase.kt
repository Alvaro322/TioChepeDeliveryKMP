package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ResumenAdministrador
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.repository.ProductRepository
import kotlinx.coroutines.flow.first

class ConsultarResumenAdministradorUseCase(
    private val productRepository: ProductRepository,
    private val orderRepository: OrderRepository,
    private val calcularResumenAdministrador: CalcularResumenAdministradorUseCase = CalcularResumenAdministradorUseCase()
) {
    suspend operator fun invoke(): AppResult<ResumenAdministrador> {
        val productsResult = productRepository.observeCatalog().first()
        if (productsResult is AppResult.Failure) return productsResult

        val ordersResult = orderRepository.observeOrdersForRole(RolUsuario.ADMIN).first()
        if (ordersResult is AppResult.Failure) return ordersResult

        return AppResult.Success(
            calcularResumenAdministrador(
                pedidos = (ordersResult as AppResult.Success).data,
                productos = (productsResult as AppResult.Success).data
            )
        )
    }
}