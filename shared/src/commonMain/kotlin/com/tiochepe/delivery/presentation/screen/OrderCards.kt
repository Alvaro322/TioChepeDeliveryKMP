package com.tiochepe.delivery.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.presentation.common.PedidoUi
import com.tiochepe.delivery.presentation.theme.TioChepePalette

/**
 * Accion "Ver detalle" de las tarjetas: App.kt la provee con el rol de la sesion.
 * Null (pruebas/previews) = la tarjeta no muestra el boton.
 */
val LocalAbrirDetallePedido = staticCompositionLocalOf<((String) -> Unit)?> { null }

@Composable
fun PedidoCard(
    order: PedidoUi,
    showDeliveryData: Boolean = true,
    actions: @Composable ColumnScope.() -> Unit = {}
) {
    OrderCard(order = order, showDeliveryData = showDeliveryData, actions = actions)
}

@Composable
fun OrderCard(
    order: PedidoUi,
    showDeliveryData: Boolean = true,
    actions: @Composable ColumnScope.() -> Unit = {}
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OrderHeader(order)
            // M5: las listas del cliente (y del repartidor antes de tomar el pedido) no traen
            // privado/entrega; en ese caso no se muestra el bloque en vez de "No registrado".
            if (showDeliveryData && (order.telefonoEntrega != null || order.direccionEntrega != null)) {
                DeliveryInfo(order)
            }
            OrderMeta(order)
            ProductList(order)
            StatusTimeline(current = order.estado)
            OrderHistory(order)
            LocalAbrirDetallePedido.current?.let { abrirDetalle ->
                if (order.id.isNotBlank()) {
                    SecondaryButton(
                        text = "Ver detalle",
                        onClick = { abrirDetalle(order.id) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            actions()
        }
    }
}

@Composable
private fun OrderHeader(order: PedidoUi) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(order.shortTitle(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(
                text = order.totalTexto,
                style = MaterialTheme.typography.headlineSmall,
                color = TioChepePalette.Burgundy,
                fontWeight = FontWeight.Black
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        StatusBadge(order.estado)
    }
}

@Composable
private fun DeliveryInfo(order: PedidoUi) {
    InfoGroup(title = "Entrega") {
        InfoLine("Tel\u00E9fono", order.telefonoEntrega ?: "No registrado")
        InfoLine("Direcci\u00F3n", order.direccionEntrega ?: "No registrada")
        order.referenciaEntrega?.takeIf { it.isNotBlank() }?.let { reference ->
            InfoLine("Referencia", reference)
        }
    }
}

@Composable
private fun OrderMeta(order: PedidoUi) {
    val hasPayment = !order.metodoPago.isNullOrBlank()
    val hasObservation = !order.observacionCliente.isNullOrBlank()
    val hasDriver = !order.repartidorNombre.isNullOrBlank()
    if (!hasPayment && !hasObservation && !hasDriver) return

    InfoGroup(title = "Pedido") {
        order.metodoPago?.takeIf { it.isNotBlank() }?.let { payment ->
            InfoLine("Pago", payment)
        }
        order.observacionCliente?.takeIf { it.isNotBlank() }?.let { observation ->
            InfoLine("Observaci\u00F3n", observation)
        }
        order.repartidorNombre?.takeIf { it.isNotBlank() }?.let { driver ->
            InfoLine("Repartidor asignado", driver)
        }
    }
}

@Composable
private fun InfoGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = TioChepePalette.GoldenSoft.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, TioChepePalette.GoldenSoft)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black, color = TioChepePalette.Burgundy)
            content()
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TioChepePalette.MutedText)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Las listas no traen items: se muestra resumenProductos. Pedidos antiguos sin resumen
 * invitan a abrir el detalle. Si los items ya vienen cargados (detalle), se listan.
 */
@Composable
private fun ProductList(order: PedidoUi) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val titulo = order.cantidadItems?.takeIf { it > 0 }?.let { "Productos ($it)" } ?: "Productos"
        Text(titulo, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
        if (order.productos.isEmpty()) {
            Text(
                text = order.resumenProductos ?: SIN_RESUMEN_PRODUCTOS,
                style = MaterialTheme.typography.bodyMedium,
                color = TioChepePalette.MutedText
            )
        }
        order.productos.forEach { product ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Text("\u2022", color = TioChepePalette.Burgundy, fontWeight = FontWeight.Bold)
                Text(
                    text = product,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TioChepePalette.MutedText
                )
            }
        }
    }
}

@Composable
private fun StatusTimeline(current: EstadoPedido) {
    if (current == EstadoPedido.CANCELADO) {
        Text("Seguimiento: pedido cancelado.", color = TioChepePalette.Danger, fontWeight = FontWeight.SemiBold)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Seguimiento", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
        trackingStates.forEach { status ->
            val isCurrent = status == current
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimelineDot(active = status.isReachedBy(current))
                Text(
                    text = if (isCurrent) "${status.timelineLabel()} (actual)" else status.timelineLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCurrent) TioChepePalette.Burgundy else TioChepePalette.MutedText,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun OrderHistory(order: PedidoUi) {
    order.ultimoCambioTexto?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = TioChepePalette.MutedText)
    }
    if (order.historialTextos.size > 1) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Historial", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
            order.historialTextos.take(4).forEach { history ->
                Text(history, style = MaterialTheme.typography.bodySmall, color = TioChepePalette.MutedText)
            }
            if (order.historialTextos.size > 4) {
                Text(
                    text = "+ ${order.historialTextos.size - 4} cambios anteriores",
                    style = MaterialTheme.typography.bodySmall,
                    color = TioChepePalette.Burgundy,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

const val SIN_RESUMEN_PRODUCTOS = "Abre el detalle para ver los productos."

private fun PedidoUi.shortTitle(): String {
    val visibleId = id.takeLast(6).ifBlank { "nuevo" }
    return "Pedido #$visibleId"
}

private val trackingStates = listOf(
    EstadoPedido.RECIBIDO,
    EstadoPedido.CONFIRMADO,
    EstadoPedido.EN_PREPARACION,
    EstadoPedido.LISTO_ENTREGA,
    EstadoPedido.EN_CAMINO,
    EstadoPedido.ENTREGADO
)

private fun EstadoPedido.isReachedBy(current: EstadoPedido): Boolean {
    val currentIndex = trackingStates.indexOf(current)
    val statusIndex = trackingStates.indexOf(this)
    return currentIndex >= 0 && statusIndex in 0..currentIndex
}

private fun EstadoPedido.timelineLabel(): String = when (this) {
    EstadoPedido.RECIBIDO -> "Recibido"
    EstadoPedido.CONFIRMADO -> "Confirmado"
    EstadoPedido.EN_PREPARACION -> "En preparaci\u00F3n"
    EstadoPedido.LISTO_ENTREGA -> "Listo"
    EstadoPedido.EN_CAMINO -> "En camino"
    EstadoPedido.ENTREGADO -> "Entregado"
    EstadoPedido.CANCELADO -> "Cancelado"
}
