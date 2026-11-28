package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido

class ValidarTransicionEstadoUseCase {
    operator fun invoke(actual: EstadoPedido, siguiente: EstadoPedido): AppResult<Unit> {
        return if (siguiente in allowedTransitions.getValue(actual)) {
            AppResult.Success(Unit)
        } else {
            AppResult.Failure(AppError.InvalidTransition)
        }
    }

    companion object {
        private val allowedTransitions = mapOf(
            EstadoPedido.RECIBIDO to setOf(EstadoPedido.CONFIRMADO, EstadoPedido.CANCELADO),
            // Igual que firestore.rules: solo recepcion cancela, y solo pedidos en estado recibido.
            EstadoPedido.CONFIRMADO to setOf(EstadoPedido.EN_PREPARACION),
            EstadoPedido.EN_PREPARACION to setOf(EstadoPedido.LISTO_ENTREGA),
            EstadoPedido.LISTO_ENTREGA to setOf(EstadoPedido.EN_CAMINO),
            EstadoPedido.EN_CAMINO to setOf(EstadoPedido.ENTREGADO),
            EstadoPedido.ENTREGADO to emptySet(),
            EstadoPedido.CANCELADO to emptySet()
        )
    }
}
