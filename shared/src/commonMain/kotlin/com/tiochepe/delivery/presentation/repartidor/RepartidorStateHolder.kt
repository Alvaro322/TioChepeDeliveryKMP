package com.tiochepe.delivery.presentation.repartidor

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.FinalizarSeguimientoUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.BandejaPedidosStateHolder
import com.tiochepe.delivery.presentation.common.PedidoUi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Bandeja de repartidor: la carga, los avisos y el cambio de estado viven en [BandejaPedidosStateHolder].
 * M11B: calcula que pedidos en_camino comparten la ubicacion y, al entregar, finaliza el seguimiento
 * antes de cambiar el estado (firestore.rules solo deja escribir el seguimiento mientras esta en_camino).
 */
class RepartidorStateHolder(
    private val consultarPedidos: ConsultarPedidosPorRolUseCase,
    cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    loadDelayMillis: Long = 350L,
    private val finalizarSeguimiento: FinalizarSeguimientoUseCase? = null
) : BandejaPedidosStateHolder<RepartidorScreenState, RepartidorScreenEffect>(
    rol = RolUsuario.REPARTIDOR,
    estadoInicial = { RepartidorScreenState() },
    cambiarEstadoPedido = cambiarEstadoPedido,
    scope = scope,
    loadDelayMillis = loadDelayMillis
) {

    fun onEvent(event: RepartidorScreenEvent) {
        when (event) {
            RepartidorScreenEvent.Load,
            RepartidorScreenEvent.Retry -> load()
            is RepartidorScreenEvent.MarcarEnCamino -> changeStatus(event.orderId, EstadoPedido.EN_CAMINO)
            is RepartidorScreenEvent.MarcarEntregado -> marcarEntregado(event.orderId)
        }
    }

    private fun marcarEntregado(orderId: String) {
        val finalizar = finalizarSeguimiento ?: return changeStatus(orderId, EstadoPedido.ENTREGADO)
        if (state.value.isBusy) return
        scope.launch {
            try {
                finalizar(orderId)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Throwable) {
                // Si falla, la ubicacion igual vence para el cliente a los 2 minutos.
            }
            changeStatus(orderId, EstadoPedido.ENTREGADO)
        }
    }

    override fun observarPedidos(): Flow<AppResult<List<Pedido>>> = consultarPedidos.observar(RolUsuario.REPARTIDOR)

    override fun RepartidorScreenState.copiar(ordersState: UiState<List<PedidoUi>>, isBusy: Boolean) =
        copy(
            ordersState = ordersState,
            isBusy = isBusy,
            pedidosEnSeguimiento = pedidosEnSeguimiento(ordersState, pedidosEnSeguimiento)
        )

    override fun crearMensaje(message: String): RepartidorScreenEffect = RepartidorScreenEffect.ShowMessage(message)

    private companion object {
        /**
         * Solo cambia con una lista ya cargada: un "Actualizar" (Loading) o un error de lectura
         * no detiene el servicio. La bandeja ya trae solo los en_camino asignados a este repartidor.
         */
        fun pedidosEnSeguimiento(ordersState: UiState<List<PedidoUi>>, anterior: Set<String>): Set<String> =
            when (ordersState) {
                is UiState.Success -> ordersState.data
                    .filter { pedido -> pedido.estado == EstadoPedido.EN_CAMINO }
                    .map { pedido -> pedido.id }
                    .toSet()
                UiState.Empty -> emptySet()
                else -> anterior
            }
    }
}
