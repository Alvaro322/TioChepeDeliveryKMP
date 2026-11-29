package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.ProductoVendido
import com.tiochepe.delivery.domain.model.RangoFechas
import com.tiochepe.delivery.domain.model.ReporteVentas

/** Calculo puro del reporte a partir de los pedidos que ya vienen filtrados por fecha. */
class CalcularReporteVentasUseCase {
    operator fun invoke(pedidos: List<Pedido>, rango: RangoFechas): ReporteVentas {
        val porEstado = EstadoPedido.entries.associateWith { estado -> pedidos.count { it.estado == estado } }
        val entregados = pedidos.filter { it.estado == EstadoPedido.ENTREGADO }
        val ventas = entregados.sumOf { it.totalCentimos }
        val ticketPromedio = if (entregados.isEmpty()) 0L else redondearDivision(ventas, entregados.size.toLong())

        val topProductos = entregados
            .flatMap { it.detalles }
            .groupBy { it.productoId }
            .map { (productoId, detalles) ->
                ProductoVendido(
                    productoId = productoId,
                    nombre = detalles.first().nombreProducto,
                    cantidad = detalles.sumOf { it.cantidad },
                    totalCentimos = detalles.sumOf { it.precioUnitarioCentimos * it.cantidad }
                )
            }
            .sortedWith(
                compareByDescending<ProductoVendido> { it.cantidad }
                    .thenByDescending { it.totalCentimos }
                    .thenBy { it.nombre }
            )
            .take(TOP_PRODUCTOS)

        val porMetodo = MetodoPagoPedido.opciones.associateWith { metodo ->
            entregados
                .filter { MetodoPagoPedido.normalizar(it.metodoPago) == metodo }
                .sumOf { it.totalCentimos }
        }

        return ReporteVentas(
            rango = rango,
            totalPedidos = pedidos.size,
            pedidosPorEstado = porEstado,
            pedidosEntregados = entregados.size,
            ventasEntregadasCentimos = ventas,
            ticketPromedioCentimos = ticketPromedio,
            topProductos = topProductos,
            ventasPorMetodoPago = porMetodo
        )
    }

    /** Division entera redondeada al centimo mas cercano (0.5 hacia arriba). */
    private fun redondearDivision(total: Long, cantidad: Long): Long = (total * 2 + cantidad) / (cantidad * 2)

    companion object {
        const val TOP_PRODUCTOS = 5
    }
}
