package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.CursorPedidos
import com.tiochepe.delivery.domain.model.PaginaPedidos
import com.tiochepe.delivery.domain.repository.OrderRepository

/** Pagina siguiente de pedidos del admin (boton "Cargar mas"). */
class ConsultarPedidosAdminUseCase(
    private val orderRepository: OrderRepository,
    private val tamanoPagina: Int = TAMANO_PAGINA
) {
    suspend operator fun invoke(despuesDe: CursorPedidos?): AppResult<PaginaPedidos> =
        orderRepository.consultarPedidosAdmin(tamanoPagina, despuesDe)

    companion object {
        const val TAMANO_PAGINA = 30
    }
}
