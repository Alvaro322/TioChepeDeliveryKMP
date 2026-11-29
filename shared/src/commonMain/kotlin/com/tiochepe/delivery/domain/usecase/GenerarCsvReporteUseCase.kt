package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.ReporteVentas
import com.tiochepe.delivery.domain.model.etiqueta
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number

data class ArchivoCsv(
    val nombreArchivo: String,
    val contenido: String
)

/**
 * Arma el CSV del reporte (separador coma, montos en soles con punto decimal).
 * No incluye datos personales de clientes: solo totales y nombres de productos.
 */
class GenerarCsvReporteUseCase {
    operator fun invoke(reporte: ReporteVentas, desde: LocalDate, hastaIncluido: LocalDate): ArchivoCsv {
        val filas = buildList {
            add(listOf("Reporte de ventas Tio Chepe Delivery"))
            add(listOf("Desde", desde.formatoPeru()))
            add(listOf("Hasta", hastaIncluido.formatoPeru()))
            add(emptyList())
            add(listOf("Indicador", "Valor"))
            add(listOf("Ventas entregadas (S/)", reporte.ventasEntregadasCentimos.comoSoles()))
            add(listOf("Pedidos en el rango", reporte.totalPedidos.toString()))
            add(listOf("Pedidos entregados", reporte.pedidosEntregados.toString()))
            add(listOf("Ticket promedio (S/)", reporte.ticketPromedioCentimos.comoSoles()))
            add(emptyList())
            add(listOf("Estado", "Pedidos"))
            EstadoPedido.entries.forEach { estado ->
                add(listOf(estado.etiqueta(), (reporte.pedidosPorEstado[estado] ?: 0).toString()))
            }
            add(emptyList())
            add(listOf("Top productos", "Cantidad", "Total (S/)"))
            reporte.topProductos.forEach { producto ->
                add(listOf(producto.nombre, producto.cantidad.toString(), producto.totalCentimos.comoSoles()))
            }
            add(emptyList())
            add(listOf("Metodo de pago", "Ventas (S/)"))
            reporte.ventasPorMetodoPago.forEach { (metodo, total) ->
                add(listOf(MetodoPagoPedido.etiqueta(metodo), total.comoSoles()))
            }
        }
        return ArchivoCsv(
            nombreArchivo = "reporte_ventas_${desde}_$hastaIncluido.csv",
            contenido = filas.joinToString(separator = "\n", postfix = "\n") { fila ->
                fila.joinToString(separator = ",") { it.escaparCsv() }
            }
        )
    }

    private fun String.escaparCsv(): String =
        if (any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"${replace("\"", "\"\"")}\"" else this

    private fun Long.comoSoles(): String {
        val signo = if (this < 0) "-" else ""
        val monto = if (this < 0) -this else this
        return "$signo${monto / 100}.${(monto % 100).toString().padStart(2, '0')}"
    }
}

/** 29/11/2026 */
fun LocalDate.formatoPeru(): String =
    "${day.toString().padStart(2, '0')}/${month.number.toString().padStart(2, '0')}/$year"
