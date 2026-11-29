package com.tiochepe.delivery.presentation.cocina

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

/** Bandeja de cocina: la carga, los avisos y el cambio de estado viven en [BandejaPedidosStateHolder]. */
class CocinaStateHolder(
    private val consultarPedidos: ConsultarPedidosPorRolUseCase,
    cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    loadDelayMillis: Long = 350L
) : BandejaPedidosStateHolder<CocinaScreenState, CocinaScreenEffect>(
    rol = RolUsuario.COCINA,
    estadoInicial = { CocinaScreenState() },
    cambiarEstadoPedido = cambiarEstadoPedido,
    scope = scope,
    loadDelayMillis = loadDelayMillis
) {

    fun onEvent(event: CocinaScreenEvent) {
        when (event) {
            CocinaScreenEvent.Load,
            CocinaScreenEvent.Retry -> load()
            is CocinaScreenEvent.MarcarEnPreparacion -> changeStatus(event.orderId, EstadoPedido.EN_PREPARACION)
            is CocinaScreenEvent.MarcarListoEntrega -> changeStatus(event.orderId, EstadoPedido.LISTO_ENTREGA)
        }
    }

    override fun observarPedidos(): Flow<AppResult<List<Pedido>>> = consultarPedidos.observar(RolUsuario.COCINA)

    override fun CocinaScreenState.copiar(ordersState: UiState<List<PedidoUi>>, isBusy: Boolean) =
        copy(ordersState = ordersState, isBusy = isBusy)

    override fun crearMensaje(message: String): CocinaScreenEffect = CocinaScreenEffect.ShowMessage(message)
}
