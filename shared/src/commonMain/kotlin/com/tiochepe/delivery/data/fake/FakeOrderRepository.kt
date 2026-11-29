package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ConteoPedidos
import com.tiochepe.delivery.domain.model.CursorPedidos
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.HistorialEstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.PaginaPedidos
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.usecase.GenerarResumenItemsUseCase
import com.tiochepe.delivery.domain.usecase.ValidarTransicionEstadoUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class FakeOrderRepository(
    initialOrders: List<Pedido> = emptyList(),
    private val operationDelayMillis: Long = 250L,
    private val validarTransicionEstado: ValidarTransicionEstadoUseCase = ValidarTransicionEstadoUseCase(),
    initialReadFailureMode: FakeFailureMode = FakeFailureMode.NONE,
    initialWriteFailureMode: FakeFailureMode = FakeFailureMode.NONE,
    private val currentRepartidorId: String = DEFAULT_REPARTIDOR_ID,
    private val currentRepartidorName: String = "Repartidor Demo",
    /** Hora actual en milisegundos; las pruebas la fijan para tener fechaCreacion conocida. */
    private val reloj: () -> Long = ::ahoraMillis,
    private val generarResumenItems: GenerarResumenItemsUseCase = GenerarResumenItemsUseCase()
) : OrderRepository {
    private val orders = MutableStateFlow(initialOrders)
    private val readFailureMode = MutableStateFlow(initialReadFailureMode)
    private val writeFailureMode = MutableStateFlow(initialWriteFailureMode)
    private val solicitudIds = initialOrders.mapNotNull { it.solicitudId }.toMutableSet()
    private val history = initialOrders.associate { order ->
        order.id to order.historial.ifEmpty { order.ultimoCambio?.let { listOf(it) }.orEmpty() }
    }.toMutableMap()
    private var nextOrderNumber = initialOrders.size + 1

    override fun observeMyOrders(): Flow<AppResult<List<Pedido>>> {
        return observeFiltered { it.clienteId == CLIENTE_ID }
    }

    override fun observeOrdersForRole(role: RolUsuario): Flow<AppResult<List<Pedido>>> {
        return observeFiltered { order -> order.visibleFor(role) }
    }

    override suspend fun createOrder(order: Pedido): AppResult<Pedido> {
        delay(operationDelayMillis)
        writeFailureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        if (order.detalles.isEmpty()) return AppResult.Failure(AppError.EmptyOrder)
        if (!MetodoPagoPedido.esValido(order.metodoPago)) {
            return AppResult.Failure(AppError.Validation("Selecciona un metodo de pago valido."))
        }

        val solicitudId = order.solicitudId
        if (solicitudId != null && !solicitudIds.add(solicitudId)) {
            return AppResult.Failure(AppError.DuplicateOrder)
        }

        val initialHistory = HistorialEstadoPedido(
            estadoAnterior = null,
            estadoNuevo = EstadoPedido.RECIBIDO,
            usuarioId = CLIENTE_ID,
            usuarioNombre = CLIENTE_NAME,
            rolVisual = ROL_CLIENTE,
            observacion = "Pedido registrado por el cliente"
        )
        val resumen = generarResumenItems(order.detalles)
        val created = order.copy(
            id = order.id.ifBlank { "pedido-${nextOrderNumber++}" },
            estado = EstadoPedido.RECIBIDO,
            metodoPago = MetodoPagoPedido.normalizar(order.metodoPago),
            historial = listOf(initialHistory),
            ultimoCambio = initialHistory,
            fechaCreacionMillis = order.fechaCreacionMillis ?: reloj(),
            resumenItems = resumen.texto,
            cantidadItems = resumen.cantidad
        )
        orders.value = orders.value + created
        history[created.id] = listOf(initialHistory)
        return AppResult.Success(created)
    }

    override suspend fun changeStatus(orderId: String, nextStatus: EstadoPedido): AppResult<Unit> {
        delay(operationDelayMillis)
        writeFailureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        val current = orders.value
        val index = current.indexOfFirst { it.id == orderId }
        if (index == -1) return AppResult.Failure(AppError.NotFound("pedido"))

        val order = current[index]
        val validation = validarTransicionEstado(order.estado, nextStatus)
        if (validation is AppResult.Failure) return validation
        if (nextStatus == EstadoPedido.EN_CAMINO &&
            !order.repartidorId.isNullOrBlank() &&
            order.repartidorId != currentRepartidorId
        ) {
            return AppResult.Failure(AppError.PermissionDenied)
        }
        if (nextStatus == EstadoPedido.ENTREGADO && order.repartidorId != currentRepartidorId) {
            return AppResult.Failure(AppError.PermissionDenied)
        }

        val statusHistory = historyForTransition(order.estado, nextStatus)
        val updated = current.toMutableList()
        val newHistory = history[orderId].orEmpty() + statusHistory
        val assignedDriverId = if (nextStatus == EstadoPedido.EN_CAMINO) currentRepartidorId else order.repartidorId
        val assignedDriverName = if (nextStatus == EstadoPedido.EN_CAMINO) currentRepartidorName else order.repartidorNombre
        updated[index] = order.copy(
            estado = nextStatus,
            repartidorId = assignedDriverId,
            repartidorNombre = assignedDriverName,
            historial = newHistory,
            ultimoCambio = statusHistory
        )
        orders.value = updated
        history[orderId] = newHistory
        return AppResult.Success(Unit)
    }

    // Igual que la consulta de Firestore: rango [desde, hasta) sobre fechaCreacion, mas reciente primero.
    // Los pedidos sin fecha (serverTimestamp pendiente) no entran, como en Firestore.
    // Como en Firestore, trae items pero no historial.
    override suspend fun consultarPedidosPorFecha(desdeMillis: Long, hastaMillis: Long): AppResult<List<Pedido>> {
        delay(operationDelayMillis)
        readFailureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        val enRango = orders.value
            .filter { order ->
                val fecha = order.fechaCreacionMillis
                fecha != null && fecha >= desdeMillis && fecha < hastaMillis
            }
            .sortedByDescending { it.fechaCreacionMillis }
            .map { it.copy(historial = emptyList(), ultimoCambio = null) }
        return AppResult.Success(enRango)
    }

    override suspend fun obtenerDetallePedido(orderId: String): AppResult<Pedido> {
        delay(operationDelayMillis)
        readFailureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        val order = orders.value.firstOrNull { it.id == orderId } ?: return AppResult.Failure(AppError.NotFound("pedido"))
        lecturasDetalle++
        val orderHistory = history[orderId].orEmpty()
        return AppResult.Success(order.copy(historial = orderHistory, ultimoCambio = orderHistory.lastOrNull()))
    }

    // Igual que orderBy(fechaCreacion desc, __name__ desc).startAfter(cursor).limit(limite).
    override suspend fun consultarPedidosAdmin(limite: Int, despuesDe: CursorPedidos?): AppResult<PaginaPedidos> {
        delay(operationDelayMillis)
        readFailureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        val ordenados = orders.value
            .filter { it.fechaCreacionMillis != null }
            .sortedWith(compareByDescending<Pedido> { it.fechaCreacionMillis }.thenByDescending { it.id })
        val desde = if (despuesDe == null) {
            ordenados
        } else {
            val cursorMillis = despuesDe.fechaSegundos * 1000L + despuesDe.fechaNanos / 1_000_000
            ordenados.filter { order ->
                val fecha = order.fechaCreacionMillis ?: 0L
                fecha < cursorMillis || (fecha == cursorMillis && order.id < despuesDe.pedidoId)
            }
        }
        val pagina = desde.take(limite)
        val cursor = pagina.lastOrNull()?.let { last ->
            val fecha = last.fechaCreacionMillis ?: 0L
            CursorPedidos(
                pedidoId = last.id,
                fechaSegundos = fecha.floorDiv(1000L),
                fechaNanos = (fecha.mod(1000L) * 1_000_000L).toInt()
            )
        }
        return AppResult.Success(
            PaginaPedidos(
                pedidos = pagina.map { it.comoLista() },
                cursor = cursor,
                hayMas = pagina.size >= limite
            )
        )
    }

    // Igual que las agregaciones count()/sum() de Firestore: cuenta todos los pedidos, sin paginar.
    override suspend fun contarPedidosAdmin(): AppResult<ConteoPedidos> {
        delay(operationDelayMillis)
        readFailureMode.value.toAppError()?.let { return AppResult.Failure(it) }
        val current = orders.value
        return AppResult.Success(
            ConteoPedidos(
                totalPedidos = current.size,
                cantidadPorEstado = EstadoPedido.entries.associateWith { estado -> current.count { it.estado == estado } },
                ventasEntregadasCentimos = current.filter { it.estado == EstadoPedido.ENTREGADO }.sumOf { it.totalCentimos }
            )
        )
    }

    /** Veces que se pidio el detalle (las pruebas verifican que las listas no lo piden). */
    var lecturasDetalle: Int = 0
        private set

    fun currentOrders(): List<Pedido> = orders.value

    fun historyEntries(orderId: String): List<HistorialEstadoPedido> = history[orderId].orEmpty()

    fun setReadFailureMode(mode: FakeFailureMode) {
        readFailureMode.value = mode
    }

    fun setWriteFailureMode(mode: FakeFailureMode) {
        writeFailureMode.value = mode
    }

    fun replaceOrders(newOrders: List<Pedido>) {
        orders.value = newOrders
        history.clear()
        history.putAll(newOrders.associate { order ->
            order.id to order.historial.ifEmpty { order.ultimoCambio?.let { listOf(it) }.orEmpty() }
        })
        solicitudIds.clear()
        solicitudIds.addAll(newOrders.mapNotNull { it.solicitudId })
        nextOrderNumber = newOrders.size + 1
    }

    // Igual que un listener de Firestore: emite al inicio y cada vez que cambia el resultado filtrado.
    // Como en Firestore, la lista trae solo el documento del pedido (sin items ni historial).
    private fun observeFiltered(predicate: (Pedido) -> Boolean): Flow<AppResult<List<Pedido>>> {
        return combine(orders, readFailureMode) { current, mode ->
            mode.toAppError()?.let { AppResult.Failure(it) }
                ?: AppResult.Success(current.filter(predicate).map { it.comoLista() })
        }.distinctUntilChanged()
    }

    private fun Pedido.comoLista(): Pedido = copy(detalles = emptyList(), historial = emptyList(), ultimoCambio = null)

    private fun Pedido.visibleFor(role: RolUsuario): Boolean = when (role) {
        RolUsuario.CLIENTE -> clienteId == CLIENTE_ID
        RolUsuario.RECEPCION -> estado == EstadoPedido.RECIBIDO
        RolUsuario.COCINA -> estado == EstadoPedido.CONFIRMADO || estado == EstadoPedido.EN_PREPARACION
        RolUsuario.REPARTIDOR -> estado == EstadoPedido.LISTO_ENTREGA ||
            (estado == EstadoPedido.EN_CAMINO && repartidorId == currentRepartidorId)
        RolUsuario.ADMIN -> true
    }

    private fun historyForTransition(previous: EstadoPedido, next: EstadoPedido): HistorialEstadoPedido {
        val actor = actorFor(next)
        return HistorialEstadoPedido(
            estadoAnterior = previous,
            estadoNuevo = next,
            usuarioId = actor.userId,
            usuarioNombre = actor.name,
            rolVisual = actor.role,
            observacion = if (next == EstadoPedido.EN_CAMINO) {
                "Pedido tomado por el repartidor y marcado en camino"
            } else {
                "Estado actualizado a ${next.name.lowercase()}"
            }
        )
    }

    private fun actorFor(next: EstadoPedido): FakeActor = when (next) {
        EstadoPedido.CONFIRMADO,
        EstadoPedido.CANCELADO -> FakeActor("recepcion-demo", "Recepcion Demo", "recepcion")
        EstadoPedido.EN_PREPARACION,
        EstadoPedido.LISTO_ENTREGA -> FakeActor("cocina-demo", "Cocina Demo", "cocina")
        EstadoPedido.EN_CAMINO,
        EstadoPedido.ENTREGADO -> FakeActor(currentRepartidorId, currentRepartidorName, "repartidor")
        EstadoPedido.RECIBIDO -> FakeActor(CLIENTE_ID, CLIENTE_NAME, ROL_CLIENTE)
    }

    private data class FakeActor(
        val userId: String,
        val name: String,
        val role: String
    )

    private companion object {
        const val CLIENTE_ID = "cliente-demo"
        const val CLIENTE_NAME = "Cliente Demo"
        const val DEFAULT_REPARTIDOR_ID = "repartidor-demo"
        const val ROL_CLIENTE = "cliente"
    }
}

@OptIn(ExperimentalTime::class)
private fun ahoraMillis(): Long = Clock.System.now().toEpochMilliseconds()
