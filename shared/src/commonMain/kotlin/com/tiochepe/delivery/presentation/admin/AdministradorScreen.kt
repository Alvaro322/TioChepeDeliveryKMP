package com.tiochepe.delivery.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.common.ProductoUi
import com.tiochepe.delivery.presentation.screen.BoundedLazyList
import com.tiochepe.delivery.presentation.screen.DangerButton
import com.tiochepe.delivery.presentation.screen.ModuleLayout
import com.tiochepe.delivery.presentation.screen.PedidoCard
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.ProductCard
import com.tiochepe.delivery.presentation.screen.SecondaryButton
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
    reportes: ReportesAdminState = ReportesAdminState(),
    onReportesEvent: (ReportesAdminEvent) -> Unit = {},
    onEvent: (AdministradorScreenEvent) -> Unit
) {
    ModuleLayout(
        title = "Administrador",
        message = message,
        onBack = onBack,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        onRefresh = {
            onEvent(AdministradorScreenEvent.Load)
            onReportesEvent(ReportesAdminEvent.Cargar)
        }
    ) {
        ReportesAdminSection(state = reportes, onEvent = onReportesEvent)

        SectionTitle(
            title = "Dashboard de supervisión",
            subtitle = "Resumen de pedidos, ventas entregadas y actividad reciente."
        )
        StateContent(
            state = state.summaryState,
            emptyMessage = "Aún no hay pedidos registrados.",
            onRetry = { onEvent(AdministradorScreenEvent.Retry) }
        ) { summary ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard(title = "Total de pedidos", value = summary.totalPedidos.toString())
                SummaryCard(title = "Ventas entregadas", value = summary.ventasEntregadasTexto)
                SummaryCard(title = "Productos disponibles", value = summary.productosDisponibles.size.toString())

                SectionTitle(title = "Cantidad por estado")
                summary.cantidades.forEach { item ->
                    SummaryCard(title = item.etiqueta, value = item.cantidad.toString())
                }

                SectionTitle(
                    title = "Últimos pedidos",
                    subtitle = "Solo lectura para supervisión. Mostrando ${summary.ultimosPedidos.size} de ${summary.totalPedidos}."
                )
                if (summary.ultimosPedidos.isEmpty()) {
                    SummaryCard(title = "Pedidos recientes", value = "Sin pedidos")
                } else {
                    BoundedLazyList(items = summary.ultimosPedidos) { order ->
                        PedidoCard(order = order, showDeliveryData = false)
                    }
                    if (summary.hayMasPedidos) {
                        SecondaryButton(
                            text = if (state.cargandoMasPedidos) "Cargando..." else "Cargar más",
                            enabled = !state.cargandoMasPedidos,
                            onClick = { onEvent(AdministradorScreenEvent.CargarMasPedidos) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                SectionTitle(title = "Últimos cambios", subtitle = "Estado actual de los pedidos más recientes.")
                if (summary.ultimosCambios.isEmpty()) {
                    SummaryCard(title = "Historial", value = "Sin historial registrado")
                } else {
                    summary.ultimosCambios.forEach { change ->
                        SummaryCard(title = "Cambio registrado", value = change)
                    }
                }
            }
        }

        ProductosSection(state = state, onEvent = onEvent)
    }

    state.formulario?.let { formulario ->
        ProductoFormularioDialog(
            formulario = formulario,
            guardando = state.guardandoProducto,
            onEvent = onEvent
        )
    }

    state.productoPorEliminar?.let { producto ->
        AlertDialog(
            onDismissRequest = { onEvent(AdministradorScreenEvent.CancelarEliminar) },
            title = { Text("Eliminar producto") },
            text = { Text("¿Eliminar \"${producto.nombre}\"? Esta acción no se puede deshacer. Los pedidos anteriores conservan sus datos.") },
            confirmButton = {
                TextButton(onClick = { onEvent(AdministradorScreenEvent.ConfirmarEliminar) }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(AdministradorScreenEvent.CancelarEliminar) }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ProductosSection(
    state: AdministradorScreenState,
    onEvent: (AdministradorScreenEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(title = "Productos", subtitle = "Crea, edita y marca la disponibilidad del catálogo.")
        PrimaryButton(
            text = "Agregar producto",
            enabled = !state.guardandoProducto,
            onClick = { onEvent(AdministradorScreenEvent.NuevoProducto) },
            modifier = Modifier.fillMaxWidth()
        )
        StateContent(
            state = state.productosState,
            emptyMessage = "Aún no hay productos registrados.",
            onRetry = { onEvent(AdministradorScreenEvent.Retry) }
        ) { productos ->
            BoundedLazyList(items = productos) { producto ->
                ProductoAdminItem(
                    producto = producto,
                    enabled = !state.guardandoProducto,
                    onEvent = onEvent
                )
            }
        }
    }
}

@Composable
private fun ProductoAdminItem(
    producto: ProductoUi,
    enabled: Boolean,
    onEvent: (AdministradorScreenEvent) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ProductCard(product = producto, actionText = null, onAction = null)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Disponible", style = MaterialTheme.typography.bodyLarge)
            Switch(
                checked = producto.disponible,
                enabled = enabled,
                onCheckedChange = { checked ->
                    onEvent(AdministradorScreenEvent.CambiarDisponible(producto.id, checked))
                }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(
                text = "Editar",
                enabled = enabled,
                onClick = { onEvent(AdministradorScreenEvent.EditarProducto(producto.id)) },
                modifier = Modifier.weight(1f)
            )
            DangerButton(
                text = "Eliminar",
                enabled = enabled,
                onClick = { onEvent(AdministradorScreenEvent.SolicitarEliminar(producto.id)) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ProductoFormularioDialog(
    formulario: ProductoFormularioUi,
    guardando: Boolean,
    onEvent: (AdministradorScreenEvent) -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!guardando) onEvent(AdministradorScreenEvent.CancelarFormulario) },
        title = { Text(if (formulario.esEdicion) "Editar producto" else "Nuevo producto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = formulario.nombre,
                    onValueChange = { onEvent(AdministradorScreenEvent.CambiarNombre(it)) },
                    label = { Text("Nombre") },
                    singleLine = true,
                    isError = formulario.errorNombre != null,
                    supportingText = formulario.errorNombre?.let { error -> { Text(error) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = formulario.descripcion,
                    onValueChange = { onEvent(AdministradorScreenEvent.CambiarDescripcion(it)) },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = formulario.precioTexto,
                    onValueChange = { onEvent(AdministradorScreenEvent.CambiarPrecio(it)) },
                    label = { Text("Precio (S/)") },
                    placeholder = { Text("18.50") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = formulario.errorPrecio != null,
                    supportingText = formulario.errorPrecio?.let { error -> { Text(error) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = formulario.categoria,
                    onValueChange = { onEvent(AdministradorScreenEvent.CambiarCategoria(it)) },
                    label = { Text("Categoría") },
                    singleLine = true,
                    isError = formulario.errorCategoria != null,
                    supportingText = formulario.errorCategoria?.let { error -> { Text(error) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !guardando,
                onClick = { onEvent(AdministradorScreenEvent.GuardarProducto) }
            ) { Text(if (guardando) "Guardando..." else "Guardar") }
        },
        dismissButton = {
            TextButton(
                enabled = !guardando,
                onClick = { onEvent(AdministradorScreenEvent.CancelarFormulario) }
            ) { Text("Cancelar") }
        }
    )
}
