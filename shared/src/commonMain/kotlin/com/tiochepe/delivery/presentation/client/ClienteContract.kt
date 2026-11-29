package com.tiochepe.delivery.presentation.client

import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.CarritoItemUi
import com.tiochepe.delivery.presentation.common.PedidoUi
import com.tiochepe.delivery.presentation.common.ProductoUi

data class ClienteScreenState(
    val catalogState: UiState<List<ProductoUi>> = UiState.Idle,
    val historyState: UiState<List<PedidoUi>> = UiState.Idle,
    val selectedSection: ClienteSection = ClienteSection.CATALOGO,
    val cartItems: List<CarritoItemUi> = emptyList(),
    val subtotalCentimos: Long = 0L,
    val subtotalTexto: String = "S/ 0.00",
    val deliveryCentimos: Long = 0L,
    val deliveryTexto: String = "S/ 0.00",
    val totalCentimos: Long = 0L,
    val totalTexto: String = "S/ 0.00",
    val direccionEntrega: String = "",
    val referenciaEntrega: String = "",
    val metodoPago: String = MetodoPagoPedido.EFECTIVO,
    val observacionCliente: String = "",
    val direccionError: String? = null,
    /** M7: direcciones de usuarios/{uid}/direcciones para elegir al confirmar. */
    val direccionesGuardadas: List<Direccion> = emptyList(),
    val direccionSeleccionadaId: String? = null,
    val isBusy: Boolean = false,
    val isConfirming: Boolean = false
)

enum class ClienteSection(val key: String, val label: String, val title: String) {
    CATALOGO("catalogo", "Cat\u00E1logo", "Cat\u00E1logo"),
    CARRITO("carrito", "Carrito", "Carrito"),
    SEGUIMIENTO("seguimiento", "Pedidos", "Mis pedidos / Seguimiento"),
    PERFIL("perfil", "Perfil", "Mi perfil")
}

sealed interface ClienteScreenEvent {
    data object Load : ClienteScreenEvent
    data object RetryCatalog : ClienteScreenEvent
    data object RetryHistory : ClienteScreenEvent
    data class SelectSection(val section: ClienteSection) : ClienteScreenEvent
    data class AddProduct(val productId: String) : ClienteScreenEvent
    data class IncreaseQuantity(val productId: String) : ClienteScreenEvent
    data class DecreaseQuantity(val productId: String) : ClienteScreenEvent
    data class DeliveryAddressChanged(val value: String) : ClienteScreenEvent
    data class DeliveryReferenceChanged(val value: String) : ClienteScreenEvent
    data class SelectSavedAddress(val direccionId: String) : ClienteScreenEvent
    data object ReloadSavedAddresses : ClienteScreenEvent
    data class PaymentMethodChanged(val value: String) : ClienteScreenEvent
    data class OrderObservationChanged(val value: String) : ClienteScreenEvent
    data object ConfirmOrder : ClienteScreenEvent
}

sealed interface ClienteScreenEffect {
    data class ShowMessage(val message: String) : ClienteScreenEffect
}
