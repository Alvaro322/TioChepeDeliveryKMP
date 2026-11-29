package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ResumenAdministrador
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.repository.ProductRepository
import kotlinx.coroutines.flow.first

class ConsultarResumenAdministradorUseCase(
    private val productRepository: ProductRepository,
    private val orderRepository: OrderRepository,
    private val calcularResumenAdministrador: CalcularResumenAdministradorUseCase = CalcularResumenAdministradorUseCase(),
    private val tamanoPagina: Int = ConsultarPedidosAdminUseCase.TAMANO_PAGINA
) {
    suspend operator fun invoke(): AppResult<ResumenAdministrador> {
        val productsResult = productRepository.observeCatalog().first()
        if (productsResult is AppResult.Failure) return productsResult

        val conteoResult = orderRepository.contarPedidosAdmin()
        if (conteoResult is AppResult.Failure) return conteoResult

        val paginaResult = orderRepository.consultarPedidosAdmin(tamanoPagina, despuesDe = null)
        if (paginaResult is AppResult.Failure) return paginaResult

        return AppResult.Success(
            calcularResumenAdministrador(
                conteo = (conteoResult as AppResult.Success).data,
                pagina = (paginaResult as AppResult.Success).data,
                productos = (productsResult as AppResult.Success).data
            )
        )
    }
}
