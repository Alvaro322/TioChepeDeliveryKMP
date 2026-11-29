package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.RangoFechas
import com.tiochepe.delivery.domain.model.ReporteVentas
import com.tiochepe.delivery.domain.repository.OrderRepository

class ConsultarReporteVentasUseCase(
    private val orderRepository: OrderRepository,
    private val calcularReporte: CalcularReporteVentasUseCase = CalcularReporteVentasUseCase()
) {
    suspend operator fun invoke(rango: RangoFechas): AppResult<ReporteVentas> {
        if (rango.hastaMillis <= rango.desdeMillis) {
            return AppResult.Failure(AppError.Validation("Elige un rango de fechas valido."))
        }
        return when (val result = orderRepository.consultarPedidosPorFecha(rango.desdeMillis, rango.hastaMillis)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(calcularReporte(result.data, rango))
        }
    }
}
