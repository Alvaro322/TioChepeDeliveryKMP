package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.HistorialEstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.ResumenAdministrador
import com.tiochepe.delivery.domain.model.RolUsuario

fun Producto.toUi(): ProductoUi = ProductoUi(
    id = id,
    nombre = nombre,
    descripcion = descripcion,
    categoria = categoria,
    precioCentimos = precioCentimos,
    precioTexto = precioCentimos.asSoles(),
    disponible = disponible
)

fun ItemCarrito.toUi(): CarritoItemUi {
    val subtotal = producto.precioCentimos * cantidad
    return CarritoItemUi(
        productId = producto.id,
        nombre = producto.nombre,
        cantidad = cantidad,
        precioUnitarioCentimos = producto.precioCentimos,
        precioUnitarioTexto = producto.precioCentimos.asSoles(),
        subtotalCentimos = subtotal,
        subtotalTexto = subtotal.asSoles()
    )
}

fun Pedido.toUi(
    showDeliveryData: Boolean = true,
    showPaymentMethod: Boolean = true,
    showCustomerObservation: Boolean = true
): PedidoUi = PedidoUi(
    id = id,
    estado = estado,
    estadoTexto = estado.asLabel(),
    totalCentimos = totalCentimos,
    totalTexto = totalCentimos.asSoles(),
    telefonoEntrega = if (showDeliveryData) telefonoEntrega else null,
    direccionEntrega = if (showDeliveryData) direccionEntrega else null,
    referenciaEntrega = if (showDeliveryData) referenciaEntrega else null,
    metodoPago = MetodoPagoPedido.etiqueta(metodoPago).takeIf { showPaymentMethod },
    observacionCliente = observacionCliente.takeIf { showCustomerObservation && it.isNotBlank() },
    repartidorNombre = repartidorNombre.takeIf { !it.isNullOrBlank() },
    productos = detalles.map { "${it.cantidad} x ${it.nombreProducto}" },
    seguimientoTexto = "Seguimiento: pedido ${estado.asLabel()}",
    ultimoCambioTexto = ultimoCambio?.let { change ->
        "Historial: \u00FAltimo cambio a ${change.estadoNuevo.asLabel()} por ${change.rolVisual}. ${change.observacion}"
    },
    historialTextos = historial.ifEmpty { ultimoCambio?.let { listOf(it) }.orEmpty() }.map { it.toHistoryText() },
    resumenProductos = resumenItems?.takeIf { it.isNotBlank() },
    cantidadItems = cantidadItems,
    ubicacionEntrega = if (showDeliveryData) ubicacionEntrega else null
)

fun ResumenAdministrador.toUi(): AdministradorResumenUi = AdministradorResumenUi(
    totalPedidos = totalPedidos,
    ventasEntregadasTexto = ventasEntregadasCentimos.asSoles(),
    cantidades = EstadoPedido.entries.map { estado ->
        EstadoCantidadUi(
            estado = estado,
            etiqueta = estado.asLabel(),
            cantidad = cantidadPorEstado[estado] ?: 0
        )
    },
    productosDisponibles = productosDisponibles.map { it.toUi() },
    // Las listas ya no leen el historial: si no hay cambios cargados se muestra el estado actual
    // de los pedidos mas recientes (el historial completo esta en "Ver detalle").
    ultimosCambios = if (ultimosCambios.isNotEmpty()) {
        ultimosCambios.map { change ->
            "${change.estadoNuevo.asLabel()} por ${change.usuarioNombre} (${change.rolVisual}): ${change.observacion}"
        }
    } else {
        ultimosPedidos.take(5).map { pedido -> "Pedido #${pedido.id.takeLast(6)}: ${pedido.estado.asLabel()}" }
    },
    ultimosPedidos = ultimosPedidos.map { pedido -> pedido.toUiForRole(RolUsuario.ADMIN) },
    hayMasPedidos = hayMasPedidos
)

private fun HistorialEstadoPedido.toHistoryText(): String {
    val previous = estadoAnterior?.asLabel() ?: "inicio"
    return "$previous -> ${estadoNuevo.asLabel()} por $rolVisual: $observacion"
}
