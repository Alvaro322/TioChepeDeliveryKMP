package com.tiochepe.delivery.presentation.repartidor

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.inAppOrderAlerts
import com.tiochepe.delivery.presentation.common.toListUiState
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

class RepartidorStateHolder(
    private val consultarPedidos: ConsultarPedidosPorRolUseCase,
    private val cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val loadDelayMillis: Long = 350L
) {
    private val _state = MutableStateFlow(RepartidorScreenState())
    val state: StateFlow<RepartidorScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RepartidorScreenEffect>()
    val effects: SharedFlow<RepartidorScreenEffect> = _effects.asSharedFlow()
    private var ordersWereLoaded = false
    private var lastOrders: List<PedidoUi> = emptyList()
    private var ordersJob: Job? = null

    fun clearPrivateState() {
        ordersJob?.cancel()
        ordersJob = null
        ordersWereLoaded = false
        lastOrders = emptyList()
        _state.value = RepartidorScreenState()
    }

    fun onEvent(event: RepartidorScreenEvent) {
        when (event) {
            RepartidorScreenEvent.Load,
            RepartidorScreenEvent.Retry -> load()
            is RepartidorScreenEvent.MarcarEnCamino -> changeStatus(event.orderId, EstadoPedido.EN_CAMINO)
            is RepartidorScreenEvent.MarcarEntregado -> changeStatus(event.orderId, EstadoPedido.ENTREGADO)
        }
    }

    /**
     * Empieza a escuchar la bandeja en tiempo real. Si ya habia una escucha activa, la reemplaza.
     * Solo la primera emision libera isBusy; las siguientes no interrumpen un cambio de estado en curso.
     */
    fun load() {
        ordersJob?.cancel()
        ordersJob = scope.launch {
            _state.update { it.copy(ordersState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            var firstEmission = true
            consultarPedidos.observar(RolUsuario.REPARTIDOR)
                .catch { emit(AppResult.Failure(AppError.ServerError)) }
                .collect { result ->
                    val releaseBusy = firstEmission
                    firstEmission = false
                    onOrdersResult(result, releaseBusy)
                }
        }
    }

    private suspend fun onOrdersResult(result: AppResult<List<Pedido>>, releaseBusy: Boolean) {
        when (result) {
            is AppResult.Failure -> _state.update {
                it.copy(
                    ordersState = UiState.Error(result.error, result.error.canRetryRead()),
                    isBusy = if (releaseBusy) false else it.isBusy
                )
            }
            is AppResult.Success -> {
                val currentOrders = result.data.map { order -> order.toUiForRole(RolUsuario.REPARTIDOR) }
                val alerts = inAppOrderAlerts(RolUsuario.REPARTIDOR, lastOrders, currentOrders, ordersWereLoaded)
                ordersWereLoaded = true
                lastOrders = currentOrders
                _state.update {
                    it.copy(ordersState = currentOrders.toListUiState(), isBusy = if (releaseBusy) false else it.isBusy)
                }
                alerts.forEach { message -> showMessage(message) }
            }
        }
    }

    private fun changeStatus(orderId: String, nextStatus: EstadoPedido) {
        if (_state.value.isBusy) return
        scope.launch {
            _state.update { it.copy(isBusy = true) }
            delay(loadDelayMillis)
            when (val result = safeResult { cambiarEstadoPedido(orderId, nextStatus) }) {
                is AppResult.Failure -> showMessage(result.error.toStatusChangeMessage())
                is AppResult.Success -> {
                    showMessage("Estado actualizado correctamente.")
                    // La escucha en tiempo real ya refleja el cambio; solo se reabre si se cerro (p. ej. por error).
                    if (ordersJob?.isActive != true) load()
                }
            }
            _state.update { it.copy(isBusy = false) }
        }
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(RepartidorScreenEffect.ShowMessage(message))
    }

    private fun AppError.toStatusChangeMessage(): String = when (this) {
        AppError.InvalidTransition,
        AppError.PermissionDenied,
        AppError.NoConnection -> toUserMessage()
        else -> "No se pudo actualizar el estado del pedido."
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }
}
