package com.tiochepe.delivery.presentation.recepcion

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.BandejaPedidosStateHolder
import com.tiochepe.delivery.presentation.common.PedidoUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow

/** Bandeja de recepcion: la carga, los avisos y el cambio de estado viven en [BandejaPedidosStateHolder]. */
class RecepcionStateHolder(
    private val consultarPedidos: ConsultarPedidosRecepcionUseCase,
    cambiarEstadoPedido: CambiarEstadoPedidoUseCase,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    loadDelayMillis: Long = 350L
) : BandejaPedidosStateHolder<RecepcionScreenState, RecepcionScreenEffect>(
    rol = RolUsuario.RECEPCION,
    estadoInicial = { RecepcionScreenState() },
    cambiarEstadoPedido = cambiarEstadoPedido,
    scope = scope,
    loadDelayMillis = loadDelayMillis
) {

    fun onEvent(event: RecepcionScreenEvent) {
        when (event) {
            RecepcionScreenEvent.Load,
            RecepcionScreenEvent.Retry -> load()
            is RecepcionScreenEvent.Confirmar -> changeStatus(event.orderId, EstadoPedido.CONFIRMADO)
            is RecepcionScreenEvent.Cancelar -> changeStatus(event.orderId, EstadoPedido.CANCELADO)
        }
    }

    override fun observarPedidos(): Flow<AppResult<List<Pedido>>> = consultarPedidos.observar()

    override fun RecepcionScreenState.copiar(ordersState: UiState<List<PedidoUi>>, isBusy: Boolean) =
        copy(ordersState = ordersState, isBusy = isBusy)

    override fun crearMensaje(message: String): RecepcionScreenEffect = RecepcionScreenEffect.ShowMessage(message)
}
