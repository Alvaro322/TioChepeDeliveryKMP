package com.tiochepe.delivery.presentation.client

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CalcularSubtotalCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CalcularTotalPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarDireccionesUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerUsuarioActualIdUseCase
import com.tiochepe.delivery.domain.usecase.ValidarUbicacionUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi
import com.tiochepe.delivery.presentation.common.ResultadoUbicacion
import com.tiochepe.delivery.presentation.common.asSoles
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.inAppOrderAlerts
import com.tiochepe.delivery.presentation.common.toListUiState
import com.tiochepe.delivery.presentation.common.toUi
import com.tiochepe.delivery.presentation.common.toUiForRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ClienteStateHolder(
    private val cargarCatalogo: CargarCatalogoUseCase,
    private val agregarProducto: AgregarProductoUseCase,
    private val cambiarCantidad: CambiarCantidadCarritoUseCase,
    private val confirmarPedido: ConfirmarPedidoUseCase,
    private val consultarPedidos: ConsultarPedidosPorRolUseCase,
    private val consultarDirecciones: ConsultarDireccionesUseCase? = null,
    private val calcularSubtotal: CalcularSubtotalCarritoUseCase = CalcularSubtotalCarritoUseCase(),
    private val calcularTotal: CalcularTotalPedidoUseCase = CalcularTotalPedidoUseCase(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val loadDelayMillis: Long = 350L,
    private val validarUbicacion: ValidarUbicacionUseCase = ValidarUbicacionUseCase(),
    /** Cierre final: el pedido se crea con el uid de la sesion (antes era el id fijo "cliente-demo"). */
    private val obtenerUsuarioActualId: ObtenerUsuarioActualIdUseCase? = null
) {
    private val _state = MutableStateFlow(ClienteScreenState())
    val state: StateFlow<ClienteScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<ClienteScreenEffect>()
    val effects: SharedFlow<ClienteScreenEffect> = _effects.asSharedFlow()

    private var cart: List<ItemCarrito> = emptyList()
    private var requestCounter = 1
    private var confirmationInProgress = false
    private var historyWasLoaded = false
    private var lastHistoryOrders: List<PedidoUi> = emptyList()
    private var historyJob: Job? = null

    fun clearPrivateState() {
        historyJob?.cancel()
        historyJob = null
        cart = emptyList()
        confirmationInProgress = false
        historyWasLoaded = false
        lastHistoryOrders = emptyList()
        _state.value = ClienteScreenState()
    }

    fun onEvent(event: ClienteScreenEvent) {
        when (event) {
            ClienteScreenEvent.Load -> loadAll()
            ClienteScreenEvent.RetryCatalog -> loadCatalog()
            ClienteScreenEvent.RetryHistory -> loadHistory()
            is ClienteScreenEvent.SelectSection -> selectSection(event.section)
            is ClienteScreenEvent.AddProduct -> addProduct(event.productId)
            is ClienteScreenEvent.IncreaseQuantity -> increaseQuantity(event.productId)
            is ClienteScreenEvent.DecreaseQuantity -> decreaseQuantity(event.productId)
            is ClienteScreenEvent.DeliveryAddressChanged -> updateDeliveryAddress(event.value)
            is ClienteScreenEvent.DeliveryReferenceChanged -> updateDeliveryReference(event.value)
            is ClienteScreenEvent.SelectSavedAddress -> selectSavedAddress(event.direccionId)
            ClienteScreenEvent.ReloadSavedAddresses -> loadSavedAddresses()
            is ClienteScreenEvent.PaymentMethodChanged -> updatePaymentMethod(event.value)
            is ClienteScreenEvent.OrderObservationChanged -> updateOrderObservation(event.value)
            ClienteScreenEvent.ConfirmOrder -> confirmOrder()
            ClienteScreenEvent.MostrarMapaEntrega -> mostrarMapa()
            is ClienteScreenEvent.MarcarUbicacion -> marcarUbicacion(event.ubicacion)
            ClienteScreenEvent.QuitarUbicacion -> quitarUbicacion()
            ClienteScreenEvent.UbicacionActualSolicitada -> iniciarBusquedaUbicacion()
            is ClienteScreenEvent.UbicacionActualRecibida -> recibirUbicacionActual(event.resultado)
        }
    }

    private fun mostrarMapa() {
        if (_state.value.isBusy) return
        _state.update { it.copy(mapaVisible = true) }
    }

    /** M11A: solo se guarda un punto dentro de rango (igual que firestore.rules). */
    private fun marcarUbicacion(ubicacion: UbicacionEntrega) {
        if (_state.value.isBusy) return
        if (!validarUbicacion.esValida(ubicacion)) {
            scope.launch { showMessage("La ubicación marcada no es válida.") }
            return
        }
        _state.update { it.copy(ubicacionEntrega = ubicacion, mapaVisible = true, buscandoUbicacion = false) }
    }

    private fun quitarUbicacion() {
        if (_state.value.isBusy) return
        _state.update { it.copy(ubicacionEntrega = null, mapaVisible = false, buscandoUbicacion = false) }
    }

    private fun iniciarBusquedaUbicacion() {
        if (_state.value.isBusy) return
        _state.update { it.copy(buscandoUbicacion = true) }
    }

    /** Si niega el permiso o no hay GPS, el pedido sigue igual con la direccion escrita. */
    private fun recibirUbicacionActual(resultado: ResultadoUbicacion) {
        _state.update { it.copy(buscandoUbicacion = false) }
        when (resultado) {
            is ResultadoUbicacion.Obtenida -> marcarUbicacion(resultado.ubicacion)
            ResultadoUbicacion.PermisoDenegado -> scope.launch {
                showMessage("Sin permiso de ubicación. Puedes registrar el pedido solo con la dirección escrita.")
            }
            ResultadoUbicacion.NoDisponible -> scope.launch {
                showMessage("No se pudo obtener tu ubicación. Marca el punto en el mapa o escribe la dirección.")
            }
        }
    }

    private fun loadAll() {
        loadCatalog()
        loadHistory()
        loadSavedAddresses()
    }

    /** M7: si falla la lectura, el cliente igual puede escribir la direccion a mano. */
    private fun loadSavedAddresses() {
        val useCase = consultarDirecciones ?: return
        scope.launch {
            val saved = when (val result = safeResult { useCase() }) {
                is AppResult.Success -> result.data
                is AppResult.Failure -> emptyList()
            }
            _state.update { current ->
                val stillExists = saved.any { it.id == current.direccionSeleccionadaId }
                current.copy(
                    direccionesGuardadas = saved,
                    direccionSeleccionadaId = if (stillExists) current.direccionSeleccionadaId else null
                )
            }
        }
    }

    private fun selectSavedAddress(direccionId: String) {
        if (_state.value.isBusy) return
        val chosen = _state.value.direccionesGuardadas.firstOrNull { it.id == direccionId } ?: return
        _state.update {
            it.copy(
                direccionEntrega = chosen.direccion,
                referenciaEntrega = chosen.referencia,
                direccionSeleccionadaId = chosen.id,
                direccionError = null
            )
        }
    }

    private fun loadCatalog() {
        scope.launch {
            _state.update { it.copy(catalogState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            when (val result = safeResult { cargarCatalogo() }) {
                is AppResult.Failure -> _state.update {
                    it.copy(catalogState = UiState.Error(result.error, result.error.canRetryRead()), isBusy = false)
                }
                is AppResult.Success -> _state.update {
                    it.copy(catalogState = result.data.map { product -> product.toUi() }.toListUiState(), isBusy = false)
                }
            }
        }
    }

    /** Escucha "Mis pedidos" en tiempo real; reemplaza la escucha anterior si existia. */
    private fun loadHistory() {
        historyJob?.cancel()
        historyJob = scope.launch {
            _state.update { it.copy(historyState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            var firstEmission = true
            consultarPedidos.observar(RolUsuario.CLIENTE)
                .catch { emit(AppResult.Failure(AppError.ServerError)) }
                .collect { result ->
                    val releaseBusy = firstEmission
                    firstEmission = false
                    onHistoryResult(result, releaseBusy)
                }
        }
    }

    private suspend fun onHistoryResult(result: AppResult<List<Pedido>>, releaseBusy: Boolean) {
        when (result) {
            is AppResult.Failure -> _state.update {
                it.copy(
                    historyState = UiState.Error(result.error, result.error.canRetryRead()),
                    isBusy = if (releaseBusy) false else it.isBusy
                )
            }
            is AppResult.Success -> {
                val currentOrders = result.data.map { order -> order.toUiForRole(RolUsuario.CLIENTE) }
                val alerts = inAppOrderAlerts(RolUsuario.CLIENTE, lastHistoryOrders, currentOrders, historyWasLoaded)
                historyWasLoaded = true
                lastHistoryOrders = currentOrders
                _state.update {
                    it.copy(historyState = currentOrders.toListUiState(), isBusy = if (releaseBusy) false else it.isBusy)
                }
                alerts.forEach { message -> showMessage(message) }
            }
        }
    }

    private fun selectSection(section: ClienteSection) {
        _state.update { it.copy(selectedSection = section) }
    }

    private fun addProduct(productId: String) {
        if (_state.value.isBusy) return
        scope.launch {
            _state.update { it.copy(isBusy = true) }
            when (val result = safeResult { agregarProducto(cart, productId) }) {
                is AppResult.Failure -> showMessage(result.error.toUserMessage())
                is AppResult.Success -> {
                    cart = result.data
                    refreshCart(isBusy = false)
                    showMessage("Producto agregado al carrito")
                    return@launch
                }
            }
            _state.update { it.copy(isBusy = false) }
        }
    }

    private fun increaseQuantity(productId: String) {
        val item = cart.firstOrNull { it.producto.id == productId } ?: return
        changeQuantity(productId, item.cantidad + 1)
    }

    private fun decreaseQuantity(productId: String) {
        val item = cart.firstOrNull { it.producto.id == productId } ?: return
        if (item.cantidad <= 1) {
            cart = cart.filterNot { it.producto.id == productId }
            refreshCart()
        } else {
            changeQuantity(productId, item.cantidad - 1)
        }
    }

    private fun changeQuantity(productId: String, quantity: Int) {
        when (val result = cambiarCantidad(cart, productId, quantity)) {
            is AppResult.Failure -> scope.launch { showMessage(result.error.toUserMessage()) }
            is AppResult.Success -> {
                cart = result.data
                refreshCart()
            }
        }
    }

    private fun updateDeliveryAddress(value: String) {
        if (_state.value.isBusy) return
        _state.update { it.copy(direccionEntrega = value, direccionError = null, direccionSeleccionadaId = null) }
    }

    private fun updateDeliveryReference(value: String) {
        if (_state.value.isBusy) return
        _state.update { it.copy(referenciaEntrega = value, direccionSeleccionadaId = null) }
    }

    private fun updatePaymentMethod(value: String) {
        if (_state.value.isBusy) return
        _state.update { it.copy(metodoPago = value) }
    }

    private fun updateOrderObservation(value: String) {
        if (_state.value.isBusy) return
        _state.update { it.copy(observacionCliente = value.take(MAX_OBSERVATION_LENGTH)) }
    }

    private fun confirmOrder() {
        if (confirmationInProgress || _state.value.isBusy) {
            scope.launch { showMessage("Espera a que termine la confirmaci\u00F3n actual.") }
            return
        }
        val current = _state.value
        if (cart.isEmpty()) {
            scope.launch { showMessage("Agrega al menos un producto al carrito.") }
            return
        }
        if (current.direccionEntrega.trim().isBlank()) {
            _state.update { it.copy(direccionError = "Ingresa la direcci\u00F3n de entrega.") }
            scope.launch { showMessage("Ingresa la direcci\u00F3n de entrega.") }
            return
        }

        val clienteId = obtenerUsuarioActualId?.invoke()
        if (clienteId == null) {
            scope.launch { showMessage(AppError.SessionExpired.toUserMessage()) }
            return
        }

        confirmationInProgress = true
        scope.launch {
            _state.update { it.copy(isBusy = true, isConfirming = true) }
            delay(loadDelayMillis)
            val requestId = "pedido-request-${requestCounter++}"
            when (val result = safeResult {
                confirmarPedido(
                    carrito = cart,
                    clienteId = clienteId,
                    solicitudId = requestId,
                    direccionEntrega = current.direccionEntrega,
                    referenciaEntrega = current.referenciaEntrega,
                    metodoPago = current.metodoPago,
                    observacionCliente = current.observacionCliente,
                    ubicacionEntrega = current.ubicacionEntrega
                )
            }) {
                is AppResult.Failure -> showOrderCreationError(result.error)
                is AppResult.Success -> {
                    cart = emptyList()
                    _state.update {
                        it.copy(
                            selectedSection = ClienteSection.SEGUIMIENTO,
                            direccionEntrega = "",
                            referenciaEntrega = "",
                            metodoPago = com.tiochepe.delivery.domain.model.MetodoPagoPedido.EFECTIVO,
                            observacionCliente = "",
                            direccionError = null,
                            direccionSeleccionadaId = null,
                            ubicacionEntrega = null,
                            mapaVisible = false,
                            buscandoUbicacion = false
                        )
                    }
                    refreshCart(isBusy = true)
                    showMessage("Pedido registrado correctamente.")
                    // Si "Mis pedidos" ya se escucha en tiempo real, el pedido nuevo aparece solo.
                    if (historyJob?.isActive != true) loadHistory()
                }
            }
            confirmationInProgress = false
            _state.update { it.copy(isBusy = false, isConfirming = false) }
        }
    }

    private suspend fun showOrderCreationError(error: AppError) {
        val message = when (error) {
            AppError.EmptyOrder -> "Agrega al menos un producto al carrito."
            is AppError.Validation -> error.message
            else -> "No se pudo registrar el pedido. Int\u00E9ntalo nuevamente."
        }
        showMessage(message)
    }

    private fun refreshCart(isBusy: Boolean = _state.value.isBusy) {
        val subtotal = calcularSubtotal(cart)
        val total = calcularTotal(cart)
        val delivery = if (cart.isEmpty()) 0L else DELIVERY_CENTIMOS
        _state.update {
            it.copy(
                cartItems = cart.map { item -> item.toUi() },
                subtotalCentimos = subtotal,
                subtotalTexto = subtotal.asSoles(),
                deliveryCentimos = delivery,
                deliveryTexto = delivery.asSoles(),
                totalCentimos = total,
                totalTexto = total.asSoles(),
                isBusy = isBusy
            )
        }
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(ClienteScreenEffect.ShowMessage(message))
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }

    private companion object {
        const val DELIVERY_CENTIMOS = 300L
        const val MAX_OBSERVATION_LENGTH = 160
    }
}
