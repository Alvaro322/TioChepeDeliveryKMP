package com.tiochepe.delivery.domain.model

/** Periodo que elige el admin en la pantalla de reportes. */
enum class FiltroReporte {
    HOY,
    ULTIMOS_7_DIAS,
    ESTE_MES,
    PERSONALIZADO
}

fun FiltroReporte.etiqueta(): String = when (this) {
    FiltroReporte.HOY -> "Hoy"
    FiltroReporte.ULTIMOS_7_DIAS -> "Últimos 7 días"
    FiltroReporte.ESTE_MES -> "Este mes"
    FiltroReporte.PERSONALIZADO -> "Personalizado"
}

/** Rango de fechaCreacion en milisegundos UTC: desde incluido, hasta excluido. */
data class RangoFechas(
    val desdeMillis: Long,
    val hastaMillis: Long
)

data class ProductoVendido(
    val productoId: String,
    val nombre: String,
    val cantidad: Int,
    val totalCentimos: Long
)

/**
 * Reporte del admin. Ventas, ticket promedio, top de productos y metodos de pago
 * cuentan solo pedidos entregados; el conteo por estado incluye todos los pedidos del rango.
 */
data class ReporteVentas(
    val rango: RangoFechas,
    val totalPedidos: Int,
    val pedidosPorEstado: Map<EstadoPedido, Int>,
    val pedidosEntregados: Int,
    val ventasEntregadasCentimos: Long,
    val ticketPromedioCentimos: Long,
    val topProductos: List<ProductoVendido>,
    /** Claves: efectivo, yape, plin (en ese orden). */
    val ventasPorMetodoPago: Map<String, Long>
)
