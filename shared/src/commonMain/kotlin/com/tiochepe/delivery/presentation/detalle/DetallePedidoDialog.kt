package com.tiochepe.delivery.presentation.detalle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.screen.StateContent
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun DetallePedidoDialog(
    state: DetallePedidoState,
    onEvent: (DetallePedidoEvent) -> Unit
) {
    val pedidoId = state.pedidoId ?: return
    AlertDialog(
        onDismissRequest = { onEvent(DetallePedidoEvent.Cerrar) },
        title = { Text("Pedido #${pedidoId.takeLast(6)}") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StateContent(
                    state = state.detalleState,
                    emptyMessage = "No se encontró el pedido.",
                    onRetry = { onEvent(DetallePedidoEvent.Reintentar) }
                ) { pedido ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Estado: ${pedido.estadoTexto}", fontWeight = FontWeight.SemiBold)
                        Text(
                            pedido.totalTexto,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TioChepePalette.Burgundy,
                            fontWeight = FontWeight.Black
                        )
                        pedido.metodoPago?.let { Text("Pago: $it") }
                        pedido.telefonoEntrega?.takeIf { it.isNotBlank() }?.let { Text("Teléfono: $it") }
                        pedido.direccionEntrega?.let { Text("Dirección: $it") }
                        pedido.referenciaEntrega?.takeIf { it.isNotBlank() }?.let { Text("Referencia: $it") }
                        pedido.observacionCliente?.let { Text("Observación: $it") }
                        pedido.repartidorNombre?.let { Text("Repartidor: $it") }

                        Text("Productos", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                        if (pedido.productos.isEmpty()) {
                            Text(pedido.resumenProductos ?: "Sin productos registrados.", color = TioChepePalette.MutedText)
                        }
                        pedido.productos.forEach { producto ->
                            Text("• $producto", color = TioChepePalette.MutedText)
                        }

                        Text("Historial", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
                        if (pedido.historialTextos.isEmpty()) {
                            Text("Sin historial registrado.", color = TioChepePalette.MutedText)
                        }
                        pedido.historialTextos.forEach { cambio ->
                            Text(cambio, style = MaterialTheme.typography.bodySmall, color = TioChepePalette.MutedText)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(DetallePedidoEvent.Cerrar) }) { Text("Cerrar") }
        }
    )
}
