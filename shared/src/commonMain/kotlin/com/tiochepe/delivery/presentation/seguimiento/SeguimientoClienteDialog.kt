package com.tiochepe.delivery.presentation.seguimiento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.common.MapaEntrega
import com.tiochepe.delivery.presentation.theme.TioChepePalette

/** M11B: pin del cliente y pin del repartidor moviendose mientras el pedido esta en camino. */
@Composable
fun SeguimientoClienteDialog(
    state: SeguimientoClienteState,
    onEvent: (SeguimientoClienteEvent) -> Unit
) {
    val pedidoId = state.pedidoId ?: return
    AlertDialog(
        onDismissRequest = { onEvent(SeguimientoClienteEvent.Cerrar) },
        title = { Text("Pedido #${pedidoId.takeLast(6)} en camino") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.cargando) {
                    CircularProgressIndicator()
                } else {
                    MapaEntrega(
                        destino = state.destino,
                        miPosicion = state.repartidor,
                        tituloMiPosicion = "Repartidor",
                        modifier = Modifier.fillMaxWidth().height(280.dp).clip(RoundedCornerShape(8.dp))
                    )
                    state.aviso?.let { aviso ->
                        Text(aviso, fontWeight = FontWeight.SemiBold, color = TioChepePalette.Burgundy)
                    }
                    state.distanciaTexto?.let { Text(it) }
                    state.actualizadoTexto?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = TioChepePalette.MutedText)
                    }
                    Text(
                        "La ubicación del repartidor solo se comparte mientras tu pedido está en camino.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TioChepePalette.MutedText
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onEvent(SeguimientoClienteEvent.Cerrar) }) { Text("Cerrar") }
        }
    )
}
