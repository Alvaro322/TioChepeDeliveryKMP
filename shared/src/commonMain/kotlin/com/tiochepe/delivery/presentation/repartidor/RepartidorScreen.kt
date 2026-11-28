package com.tiochepe.delivery.presentation.repartidor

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
fun RepartidorScreen(
    state: RepartidorScreenState,
    message: String?,
    onBack: (() -> Unit)?,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    onEvent: (RepartidorScreenEvent) -> Unit
) {
    ModuleLayout(
        title = "Repartidor",
        message = message,
        onBack = onBack,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        onRefresh = { onEvent(RepartidorScreenEvent.Load) }
    ) {
        SectionTitle(
            title = "Pedidos para entrega",
            subtitle = "Revisa direcci\u00F3n y referencia antes de avanzar el reparto."
        )
        StateContent(
            state = state.ordersState,
            emptyMessage = "No hay pedidos listos para reparto.",
            onRetry = { onEvent(RepartidorScreenEvent.Retry) }
        ) { orders ->
            BoundedLazyList(items = orders) { order ->
                PedidoCard(order = order) {
                    if (order.estado == EstadoPedido.LISTO_ENTREGA) {
                        PrimaryButton(
                            text = "Marcar en camino",
                            enabled = !state.isBusy,
                            onClick = { onEvent(RepartidorScreenEvent.MarcarEnCamino(order.id)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (order.estado == EstadoPedido.EN_CAMINO) {
                        PrimaryButton(
                            text = "Marcar entregado",
                            enabled = !state.isBusy,
                            onClick = { onEvent(RepartidorScreenEvent.MarcarEntregado(order.id)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
