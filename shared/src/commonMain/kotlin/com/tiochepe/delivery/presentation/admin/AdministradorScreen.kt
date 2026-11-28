package com.tiochepe.delivery.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.screen.BoundedLazyList
import com.tiochepe.delivery.presentation.screen.ModuleLayout
import com.tiochepe.delivery.presentation.screen.PedidoCard
import com.tiochepe.delivery.presentation.screen.ProductCard
import com.tiochepe.delivery.presentation.screen.SectionTitle
import com.tiochepe.delivery.presentation.screen.StateContent
import com.tiochepe.delivery.presentation.screen.SummaryCard

@Composable
fun AdministradorScreen(
    state: AdministradorScreenState,
    message: String?,
    onBack: (() -> Unit)?,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    onEvent: (AdministradorScreenEvent) -> Unit
) {
    ModuleLayout(
        title = "Administrador",
        message = message,
        onBack = onBack,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        onRefresh = { onEvent(AdministradorScreenEvent.Load) }
    ) {
        SectionTitle(
            title = "Dashboard de supervisi\u00F3n",
            subtitle = "Resumen de pedidos, ventas entregadas y actividad reciente."
        )
        StateContent(
            state = state.summaryState,
            emptyMessage = "A\u00FAn no hay pedidos registrados.",
            onRetry = { onEvent(AdministradorScreenEvent.Retry) }
        ) { summary ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard(title = "Total de pedidos", value = summary.totalPedidos.toString())
                SummaryCard(title = "Ventas entregadas", value = summary.ventasEntregadasTexto)

                SectionTitle(title = "Cantidad por estado")
                summary.cantidades.forEach { item ->
                    SummaryCard(title = item.etiqueta, value = item.cantidad.toString())
                }

                SectionTitle(title = "\u00DAltimos pedidos", subtitle = "Solo lectura para supervisi\u00F3n.")
                if (summary.ultimosPedidos.isEmpty()) {
                    SummaryCard(title = "Pedidos recientes", value = "Sin pedidos")
                } else {
                    BoundedLazyList(items = summary.ultimosPedidos) { order ->
                        PedidoCard(order = order, showDeliveryData = false)
                    }
                }

                SectionTitle(title = "Productos disponibles")
                BoundedLazyList(items = summary.productosDisponibles) { product ->
                    ProductCard(product = product, actionText = null, onAction = null)
                }

                SectionTitle(title = "\u00DAltimos cambios")
                if (summary.ultimosCambios.isEmpty()) {
                    SummaryCard(title = "Historial", value = "Sin historial registrado")
                } else {
                    summary.ultimosCambios.forEach { change ->
                        SummaryCard(title = "Cambio registrado", value = change)
                    }
                }
            }
        }
    }
}
