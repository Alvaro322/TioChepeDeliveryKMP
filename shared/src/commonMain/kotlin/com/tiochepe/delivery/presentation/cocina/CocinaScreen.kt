package com.tiochepe.delivery.presentation.cocina

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.presentation.screen.BoundedLazyList
import com.tiochepe.delivery.presentation.screen.ModuleLayout
import com.tiochepe.delivery.presentation.screen.PedidoCard
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.SectionTitle
import com.tiochepe.delivery.presentation.screen.StateContent

@Composable
fun CocinaScreen(
    state: CocinaScreenState,
    message: String?,
    onBack: (() -> Unit)?,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    onEvent: (CocinaScreenEvent) -> Unit
) {
    ModuleLayout(
        title = "Cocina",
        message = message,
        onBack = onBack,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        onRefresh = { onEvent(CocinaScreenEvent.Load) }
    ) {
        SectionTitle(
            title = "Pedidos para cocina",
            subtitle = "Avanza cada pedido de confirmaci\u00F3n a preparaci\u00F3n y entrega."
        )
        StateContent(
            state = state.ordersState,
            emptyMessage = "No hay pedidos pendientes de preparaci\u00F3n.",
            onRetry = { onEvent(CocinaScreenEvent.Retry) }
        ) { orders ->
            BoundedLazyList(items = orders) { order ->
                PedidoCard(order = order, showDeliveryData = false) {
                    if (order.estado == EstadoPedido.CONFIRMADO) {
                        PrimaryButton(
                            text = "Iniciar preparaci\u00F3n",
                            enabled = !state.isBusy,
                            onClick = { onEvent(CocinaScreenEvent.MarcarEnPreparacion(order.id)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (order.estado == EstadoPedido.EN_PREPARACION) {
                        PrimaryButton(
                            text = "Marcar listo para entrega",
                            enabled = !state.isBusy,
                            onClick = { onEvent(CocinaScreenEvent.MarcarListoEntrega(order.id)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
