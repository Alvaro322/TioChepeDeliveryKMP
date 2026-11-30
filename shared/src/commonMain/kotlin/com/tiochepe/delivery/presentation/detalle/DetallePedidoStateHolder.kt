package com.tiochepe.delivery.presentation.detalle

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.GenerarEnlaceRutaUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.toUiForRole
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Detalle de un pedido (items + historial). Se comparte entre todos los modulos:
 * las listas solo traen el documento del pedido y el detalle se lee al abrirlo.
 */
class DetallePedidoStateHolder(
    private val obtenerDetallePedido: ObtenerDetallePedidoUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val generarEnlaceRuta: GenerarEnlaceRutaUseCase = GenerarEnlaceRutaUseCase()
) {
    private val _state = MutableStateFlow(DetallePedidoState())
    val state: StateFlow<DetallePedidoState> = _state.asStateFlow()

    private var rolActual: RolUsuario = RolUsuario.CLIENTE
    private var cargaJob: Job? = null

    fun onEvent(event: DetallePedidoEvent) {
        when (event) {
            is DetallePedidoEvent.Abrir -> {
                rolActual = event.rol
                cargar(event.pedidoId)
            }
            DetallePedidoEvent.Reintentar -> _state.value.pedidoId?.let { cargar(it) }
            DetallePedidoEvent.Cerrar -> clearPrivateState()
        }
    }

    fun clearPrivateState() {
        cargaJob?.cancel()
        cargaJob = null
        _state.value = DetallePedidoState()
    }

    private fun cargar(pedidoId: String) {
        val rol = rolActual
        cargaJob?.cancel()
        _state.value = DetallePedidoState(pedidoId = pedidoId, detalleState = UiState.Loading)
        cargaJob = scope.launch {
            val result = try {
                obtenerDetallePedido(pedidoId, rol)
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (_: Throwable) {
                AppResult.Failure(AppError.ServerError)
            }
            val nuevoEstado = when (result) {
                is AppResult.Failure -> UiState.Error(result.error, result.error.canRetryRead())
                is AppResult.Success -> UiState.Success(result.data.toUiForRole(rol))
            }
            val mapa = (result as? AppResult.Success)?.data?.let { pedido -> mapaParaRepartidor(pedido, rol) }
            _state.update { current ->
                // Si el usuario cerro o abrio otro pedido mientras cargaba, se descarta.
                if (current.pedidoId == pedidoId) {
                    current.copy(detalleState = nuevoEstado, mapaRepartidor = mapa)
                } else {
                    current
                }
            }
        }
    }

    /** M11A: el mapa con "Como llegar" solo se muestra al repartidor cuando el pedido esta en camino. */
    private fun mapaParaRepartidor(pedido: Pedido, rol: RolUsuario): MapaRepartidorUi? {
        if (rol != RolUsuario.REPARTIDOR || pedido.estado != EstadoPedido.EN_CAMINO) return null
        val destino = pedido.ubicacionEntrega ?: return null
        val enlace = generarEnlaceRuta(destino) ?: return null
        return MapaRepartidorUi(destino = destino, enlaceRuta = enlace)
    }
}
