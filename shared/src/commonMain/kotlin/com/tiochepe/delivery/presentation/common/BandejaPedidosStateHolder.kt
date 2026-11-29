package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.presentation.UiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado comun de las bandejas de pedidos (recepcion, cocina, repartidor). */
interface EstadoBandejaPedidos {
    val ordersState: UiState<List<PedidoUi>>
    val isBusy: Boolean
}

/**
 * M9: logica compartida por los StateHolders de bandeja de pedidos.
 * Escucha los pedidos en tiempo real, emite avisos in-app, cambia estados y publica mensajes.
 * Cada subclase solo indica su rol, de donde observa los pedidos y como construye su estado/efecto.
 */
abstract class BandejaPedidosStateHolder<S : EstadoBandejaPedidos, E>(
    private val rol: RolUsuario,
    private val estadoInicial: () -> S,
    private val cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    private val scope: CoroutineScope,
    private val loadDelayMillis: Long
) {
    private val _state = MutableStateFlow(estadoInicial())
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<E>()
    val effects: SharedFlow<E> = _effects.asSharedFlow()
    private var ordersWereLoaded = false
    private var lastOrders: List<PedidoUi> = emptyList()
    private var ordersJob: Job? = null

    /** Flujo en tiempo real de los pedidos visibles para esta bandeja. */
    protected abstract fun observarPedidos(): Flow<AppResult<List<Pedido>>>

    /** Copia el estado de la pantalla con nuevos valores comunes. */
    protected abstract fun S.copiar(
        ordersState: UiState<List<PedidoUi>> = this.ordersState,
        isBusy: Boolean = this.isBusy
    ): S

    /** Efecto de mensaje propio de la pantalla. */
    protected abstract fun crearMensaje(message: String): E

    fun clearPrivateState() {
        ordersJob?.cancel()
        ordersJob = null
        ordersWereLoaded = false
        lastOrders = emptyList()
        _state.value = estadoInicial()
    }

    /**
     * Empieza a escuchar la bandeja en tiempo real. Si ya habia una escucha activa, la reemplaza.
     * Solo la primera emision libera isBusy; las siguientes no interrumpen un cambio de estado en curso.
     */
    fun load() {
        ordersJob?.cancel()
        ordersJob = scope.launch {
            _state.update { it.copiar(ordersState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            var firstEmission = true
            observarPedidos()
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
                it.copiar(
                    ordersState = UiState.Error(result.error, result.error.canRetryRead()),
                    isBusy = if (releaseBusy) false else it.isBusy
                )
            }
            is AppResult.Success -> {
                val currentOrders = result.data.map { order -> order.toUiForRole(rol) }
                val alerts = inAppOrderAlerts(rol, lastOrders, currentOrders, ordersWereLoaded)
                ordersWereLoaded = true
                lastOrders = currentOrders
                _state.update {
                    it.copiar(ordersState = currentOrders.toListUiState(), isBusy = if (releaseBusy) false else it.isBusy)
                }
                alerts.forEach { message -> showMessage(message) }
            }
        }
    }

    protected fun changeStatus(orderId: String, nextStatus: EstadoPedido) {
        if (_state.value.isBusy) return
        scope.launch {
            _state.update { it.copiar(isBusy = true) }
            delay(loadDelayMillis)
            when (val result = safeResult { cambiarEstadoPedido(orderId, nextStatus) }) {
                is AppResult.Failure -> showMessage(result.error.toStatusChangeMessage())
                is AppResult.Success -> {
                    showMessage("Estado actualizado correctamente.")
                    // La escucha en tiempo real ya refleja el cambio; solo se reabre si se cerro (p. ej. por error).
                    if (ordersJob?.isActive != true) load()
                }
            }
            _state.update { it.copiar(isBusy = false) }
        }
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(crearMensaje(message))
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
