package com.tiochepe.delivery.presentation.recepcion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.presentation.screen.BoundedLazyList
import com.tiochepe.delivery.presentation.screen.DangerButton
import com.tiochepe.delivery.presentation.screen.ModuleLayout
import com.tiochepe.delivery.presentation.screen.PedidoCard
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.SectionTitle
import com.tiochepe.delivery.presentation.screen.StateContent

@Composable
fun RecepcionScreen(
    state: RecepcionScreenState,
    message: String?,
    onBack: (() -> Unit)?,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    onEvent: (RecepcionScreenEvent) -> Unit
) {
    ModuleLayout(
        title = "Recepci\u00F3n",
        message = message,
        onBack = onBack,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        onRefresh = { onEvent(RecepcionScreenEvent.Load) }
    ) {
        SectionTitle(
            title = "Pedidos recibidos",
            subtitle = "Confirma pedidos v\u00E1lidos o cancela los que no correspondan."
        )
        StateContent(
            state = state.ordersState,
            emptyMessage = "No hay pedidos recibidos.",
            onRetry = { onEvent(RecepcionScreenEvent.Retry) }
        ) { orders ->
            BoundedLazyList(items = orders) { order ->
                PedidoCard(order = order) {
                    if (order.estado == EstadoPedido.RECIBIDO) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryButton(
                                text = "Confirmar",
                                enabled = !state.isBusy,
                                onClick = { onEvent(RecepcionScreenEvent.Confirmar(order.id)) },
                                modifier = Modifier.weight(1f)
                            )
                            DangerButton(
                                text = "Cancelar",
                                enabled = !state.isBusy,
                                onClick = { onEvent(RecepcionScreenEvent.Cancelar(order.id)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
