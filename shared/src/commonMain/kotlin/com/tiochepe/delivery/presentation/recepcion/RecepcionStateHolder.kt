package com.tiochepe.delivery.presentation.recepcion

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.PedidoUi
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.inAppOrderAlerts
import com.tiochepe.delivery.presentation.common.toListUiState
import com.tiochepe.delivery.presentation.common.toUiForRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecepcionStateHolder(
    private val consultarPedidos: ConsultarPedidosRecepcionUseCase,
    private val cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val loadDelayMillis: Long = 350L
) {
    private val _state = MutableStateFlow(RecepcionScreenState())
    val state: StateFlow<RecepcionScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<RecepcionScreenEffect>()
    val effects: SharedFlow<RecepcionScreenEffect> = _effects.asSharedFlow()
    private var ordersWereLoaded = false
    private var lastOrders: List<PedidoUi> = emptyList()

    fun clearPrivateState() {
        ordersWereLoaded = false
        lastOrders = emptyList()
        _state.value = RecepcionScreenState()
    }

    fun onEvent(event: RecepcionScreenEvent) {
        when (event) {
            RecepcionScreenEvent.Load,
            RecepcionScreenEvent.Retry -> load()
            is RecepcionScreenEvent.Confirmar -> changeStatus(event.orderId, EstadoPedido.CONFIRMADO)
            is RecepcionScreenEvent.Cancelar -> changeStatus(event.orderId, EstadoPedido.CANCELADO)
        }
    }

    fun load() {
        scope.launch {
            _state.update { it.copy(ordersState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            when (val result = safeResult { consultarPedidos() }) {
                is AppResult.Failure -> _state.update {
                    it.copy(ordersState = UiState.Error(result.error, result.error.canRetryRead()), isBusy = false)
                }
                is AppResult.Success -> {
                    val currentOrders = result.data.map { order -> order.toUiForRole(RolUsuario.RECEPCION) }
                    val alerts = inAppOrderAlerts(RolUsuario.RECEPCION, lastOrders, currentOrders, ordersWereLoaded)
                    ordersWereLoaded = true
                    lastOrders = currentOrders
                    _state.update {
                        it.copy(ordersState = currentOrders.toListUiState(), isBusy = false)
                    }
                    alerts.forEach { message -> showMessage(message) }
                }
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
                    load()
                }
            }
            _state.update { it.copy(isBusy = false) }
        }
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(RecepcionScreenEffect.ShowMessage(message))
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
