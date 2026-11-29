package com.tiochepe.delivery.presentation.repartidor

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.BandejaPedidosStateHolder
import com.tiochepe.delivery.presentation.common.PedidoUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow

/** Bandeja de repartidor: la carga, los avisos y el cambio de estado viven en [BandejaPedidosStateHolder]. */
class RepartidorStateHolder(
    private val consultarPedidos: ConsultarPedidosPorRolUseCase,
    cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    loadDelayMillis: Long = 350L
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
            is RepartidorScreenEvent.MarcarEntregado -> changeStatus(event.orderId, EstadoPedido.ENTREGADO)
        }
    }

    override fun observarPedidos(): Flow<AppResult<List<Pedido>>> = consultarPedidos.observar(RolUsuario.REPARTIDOR)

    override fun RepartidorScreenState.copiar(ordersState: UiState<List<PedidoUi>>, isBusy: Boolean) =
        copy(ordersState = ordersState, isBusy = isBusy)

    override fun crearMensaje(message: String): RepartidorScreenEffect = RepartidorScreenEffect.ShowMessage(message)
}
