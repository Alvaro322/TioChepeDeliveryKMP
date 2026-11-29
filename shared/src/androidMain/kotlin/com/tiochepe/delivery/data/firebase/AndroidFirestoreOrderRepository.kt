package com.tiochepe.delivery.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.HistorialEstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.usecase.ValidarTransicionEstadoUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.Date

class AndroidFirestoreOrderRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val validarTransicionEstado: ValidarTransicionEstadoUseCase = ValidarTransicionEstadoUseCase()
) : OrderRepository {
    override fun observeMyOrders(): Flow<AppResult<List<Pedido>>> = flow {
        val userId = currentUserIdOrNull()
        if (userId == null) {
            emit(AppResult.Failure(AppError.SessionExpired))
        } else {
            emitAll(observeQuery(firestore.collection(ORDERS_COLLECTION).whereEqualTo(FIELD_CLIENTE_ID, userId)))
        }
    }

    override fun observeOrdersForRole(role: RolUsuario): Flow<AppResult<List<Pedido>>> = flow {
        when (role) {
            RolUsuario.CLIENTE -> {
                val userId = currentUserIdOrNull()
                if (userId == null) {
                    emit(AppResult.Failure(AppError.SessionExpired))
                } else {
                    emitAll(observeQuery(firestore.collection(ORDERS_COLLECTION).whereEqualTo(FIELD_CLIENTE_ID, userId)))
                }
            }
            RolUsuario.RECEPCION -> emitAll(observeQuery(queryByStatuses(listOf(EstadoPedido.RECIBIDO))))
            RolUsuario.COCINA -> emitAll(
                observeQuery(queryByStatuses(listOf(EstadoPedido.CONFIRMADO, EstadoPedido.EN_PREPARACION)))
            )
            RolUsuario.REPARTIDOR -> {
                val userId = currentUserIdOrNull()
                if (userId == null) {
                    emit(AppResult.Failure(AppError.SessionExpired))
                } else {
                    emitAll(observeRepartidorOrders(userId))
                }
            }
            RolUsuario.ADMIN -> emitAll(observeQuery(firestore.collection(ORDERS_COLLECTION)))
        }
    }

    override suspend fun createOrder(order: Pedido): AppResult<Pedido> = try {
        if (order.detalles.isEmpty()) return AppResult.Failure(AppError.EmptyOrder)
        val userId = currentUserIdOrNull() ?: return AppResult.Failure(AppError.SessionExpired)
        when (val profile = loadClientProfile(userId)) {
            is AppResult.Failure -> profile
            is AppResult.Success -> {
                val clientProfile = profile.data
                val orderReference = firestore.collection(ORDERS_COLLECTION).document()
                val subtotalCentimos = order.detalles.sumOf { detail -> detail.precioUnitarioCentimos * detail.cantidad }
                val deliveryCentimos = (order.totalCentimos - subtotalCentimos).coerceAtLeast(0L)
                val metodoPago = MetodoPagoPedido.normalizar(order.metodoPago)
                if (!MetodoPagoPedido.esValido(metodoPago)) {
                    return AppResult.Failure(AppError.Validation("Selecciona un metodo de pago valido."))
                }
                val orderData = mapOf(
                    FIELD_CLIENTE_ID to userId,
                    FIELD_CLIENTE_NOMBRE to clientProfile.nombre,
                    FIELD_CLIENTE_TELEFONO to clientProfile.telefono,
                    FIELD_DIRECCION to order.direccionEntrega.orEmpty(),
                    FIELD_REFERENCIA to order.referenciaEntrega.orEmpty(),
                    FIELD_ESTADO to EstadoPedido.RECIBIDO.toFirestoreValue(),
                    FIELD_TOTAL_CENTIMOS to order.totalCentimos,
                    FIELD_DELIVERY_CENTIMOS to deliveryCentimos,
                    FIELD_METODO_PAGO to metodoPago,
                    FIELD_OBSERVACION_CLIENTE to order.observacionCliente.trim(),
                    FIELD_FECHA_CREACION to FieldValue.serverTimestamp(),
                    FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp()
                )

                val batch = firestore.batch()
                batch.set(orderReference, orderData)
                order.detalles.forEach { detail ->
                    val itemReference = orderReference.collection(ITEMS_COLLECTION).document(detail.productoId)
                    batch.set(
                        itemReference,
                        mapOf(
                            FIELD_PRODUCTO_ID to detail.productoId,
                            FIELD_ITEM_NOMBRE to detail.nombreProducto,
                            FIELD_CANTIDAD to detail.cantidad,
                            FIELD_PRECIO_UNITARIO_CENTIMOS to detail.precioUnitarioCentimos,
                            FIELD_SUBTOTAL_CENTIMOS to detail.precioUnitarioCentimos * detail.cantidad
                        )
                    )
                }
                val initialHistory = HistorialEstadoPedido(
                    estadoAnterior = null,
                    estadoNuevo = EstadoPedido.RECIBIDO,
                    usuarioId = userId,
                    usuarioNombre = clientProfile.nombre,
                    rolVisual = ROL_CLIENTE,
                    observacion = INITIAL_HISTORY_OBSERVATION
                )
                batch.set(
                    orderReference.collection(HISTORY_COLLECTION).document(),
                    initialHistory.toFirestoreData()
                )
                batch.commit().awaitTask()

                AppResult.Success(
                    order.copy(
                        id = orderReference.id,
                        clienteId = userId,
                        telefonoEntrega = clientProfile.telefono,
                        estado = EstadoPedido.RECIBIDO,
                        metodoPago = metodoPago,
                        observacionCliente = order.observacionCliente.trim(),
                        ultimoCambio = initialHistory
                    )
                )
            }
        }
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun changeStatus(orderId: String, nextStatus: EstadoPedido): AppResult<Unit> = try {
        val orderReference = firestore.collection(ORDERS_COLLECTION).document(orderId)
        val snapshot = orderReference.get().awaitTask()
        if (!snapshot.exists()) return AppResult.Failure(AppError.NotFound("pedido"))
        val currentStatus = estadoPedidoFromFirestore(snapshot.getString(FIELD_ESTADO))
            ?: return AppResult.Failure(AppError.InvalidTransition)
        val validation = validarTransicionEstado(currentStatus, nextStatus)
        if (validation is AppResult.Failure) return validation
        val userId = currentUserIdOrNull() ?: return AppResult.Failure(AppError.SessionExpired)
        val actor = when (val profile = loadActorProfile(userId)) {
            is AppResult.Failure -> return profile
            is AppResult.Success -> profile.data
        }
        val history = HistorialEstadoPedido(
            estadoAnterior = currentStatus,
            estadoNuevo = nextStatus,
            usuarioId = userId,
            usuarioNombre = actor.nombre,
            rolVisual = actor.rolVisual,
            observacion = if (nextStatus == EstadoPedido.EN_CAMINO) {
                "Pedido tomado por el repartidor y marcado en camino"
            } else {
                "Estado actualizado a ${nextStatus.toFirestoreValue()}"
            }
        )

        val updateData = mutableMapOf<String, Any>(
            FIELD_ESTADO to nextStatus.toFirestoreValue(),
            FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp()
        )
        if (nextStatus == EstadoPedido.EN_CAMINO) {
            val currentDriverId = snapshot.getString(FIELD_REPARTIDOR_ID)
            if (!currentDriverId.isNullOrBlank() && currentDriverId != userId) {
                return AppResult.Failure(AppError.PermissionDenied)
            }
            updateData[FIELD_REPARTIDOR_ID] = userId
            updateData[FIELD_REPARTIDOR_NOMBRE] = actor.nombre
            updateData[FIELD_FECHA_ASIGNACION] = FieldValue.serverTimestamp()
        }
        if (nextStatus == EstadoPedido.ENTREGADO) {
            val currentDriverId = snapshot.getString(FIELD_REPARTIDOR_ID)
            if (currentDriverId != userId) return AppResult.Failure(AppError.PermissionDenied)
        }

        val batch = firestore.batch()
        batch.update(orderReference, updateData)
        batch.set(orderReference.collection(HISTORY_COLLECTION).document(), history.toFirestoreData())
        batch.commit().awaitTask()
        AppResult.Success(Unit)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    /**
     * Rango sobre un solo campo (fechaCreacion) + orderBy del mismo campo: usa el indice automatico
     * de campo unico, no necesita indice compuesto. Las reglas ya permiten al admin leer pedidos.
     */
    override suspend fun consultarPedidosPorFecha(desdeMillis: Long, hastaMillis: Long): AppResult<List<Pedido>> = try {
        val snapshot = firestore.collection(ORDERS_COLLECTION)
            .whereGreaterThanOrEqualTo(FIELD_FECHA_CREACION, Timestamp(Date(desdeMillis)))
            .whereLessThan(FIELD_FECHA_CREACION, Timestamp(Date(hastaMillis)))
            .orderBy(FIELD_FECHA_CREACION, Query.Direction.DESCENDING)
            .get()
            .awaitTask()
        loadOrders(snapshot.documents)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    private fun queryByStatuses(statuses: List<EstadoPedido>): Query {
        val values = statuses.map { status -> status.toFirestoreValue() }
        return if (values.size == 1) {
            firestore.collection(ORDERS_COLLECTION).whereEqualTo(FIELD_ESTADO, values.first())
        } else {
            firestore.collection(ORDERS_COLLECTION).whereIn(FIELD_ESTADO, values)
        }
    }

    private fun observeRepartidorOrders(userId: String): Flow<AppResult<List<Pedido>>> {
        val readyQuery = firestore.collection(ORDERS_COLLECTION)
            .whereEqualTo(FIELD_ESTADO, EstadoPedido.LISTO_ENTREGA.toFirestoreValue())
        val assignedQuery = firestore.collection(ORDERS_COLLECTION)
            .whereEqualTo(FIELD_ESTADO, EstadoPedido.EN_CAMINO.toFirestoreValue())
            .whereEqualTo(FIELD_REPARTIDOR_ID, userId)

        return combine(observeQuery(readyQuery), observeQuery(assignedQuery)) { ready, assigned ->
            when {
                ready is AppResult.Failure -> ready
                assigned is AppResult.Failure -> assigned
                ready is AppResult.Success && assigned is AppResult.Success ->
                    AppResult.Success((ready.data + assigned.data).distinctBy { order -> order.id })
                else -> AppResult.Failure(AppError.ServerError)
            }
        }
    }

    /**
     * Escucha la consulta en tiempo real. Cada snapshot vuelve a leer items e historial;
     * si llega un snapshot nuevo mientras se procesa el anterior, el anterior se cancela.
     * El listener se elimina en awaitClose cuando la pantalla deja de observar.
     */
    private fun observeQuery(query: Query): Flow<AppResult<List<Pedido>>> = callbackFlow {
        var loadJob: Job? = null
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                loadJob?.cancel()
                trySend(AppResult.Failure(AndroidFirebaseErrorMapper.map(error)))
                close()
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            loadJob?.cancel()
            loadJob = launch { send(loadOrders(snapshot.documents)) }
        }
        awaitClose {
            loadJob?.cancel()
            registration.remove()
        }
    }

    private suspend fun loadOrders(
        documents: List<com.google.firebase.firestore.DocumentSnapshot>
    ): AppResult<List<Pedido>> = try {
        val orders = documents
            .sortedWith(
                compareByDescending<com.google.firebase.firestore.DocumentSnapshot> { document ->
                    document.getTimestamp(FIELD_FECHA_CREACION)?.toDate()?.time ?: 0L
                }.thenBy { document -> document.id }
            )
            .mapNotNull { document ->
                val items = document.reference.collection(ITEMS_COLLECTION).get().awaitTask()
                    .documents
                    .mapNotNull { item -> item.toDetallePedido() }
                val history = loadHistory(document.reference)
                document.toPedido(items, history)
            }
        AppResult.Success(orders)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    private suspend fun loadClientProfile(userId: String): AppResult<ClientProfile> = try {
        val snapshot = firestore.collection(USERS_COLLECTION).document(userId).get().awaitTask()
        if (!snapshot.exists()) return AppResult.Failure(AppError.MissingProfile)
        val nombre = snapshot.getString(FIELD_NOMBRE)?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.MissingProfile)
        AppResult.Success(
            ClientProfile(
                nombre = nombre,
                telefono = snapshot.getString(FIELD_TELEFONO).orEmpty()
            )
        )
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    private suspend fun loadActorProfile(userId: String): AppResult<ActorProfile> = try {
        val snapshot = firestore.collection(USERS_COLLECTION).document(userId).get().awaitTask()
        if (!snapshot.exists()) return AppResult.Failure(AppError.MissingProfile)
        val nombre = snapshot.getString(FIELD_NOMBRE)?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.MissingProfile)
        val rolVisual = snapshot.getString(FIELD_ROL_VISUAL)?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.InvalidRole)
        AppResult.Success(ActorProfile(nombre = nombre, rolVisual = rolVisual))
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    private suspend fun loadHistory(
        orderReference: com.google.firebase.firestore.DocumentReference
    ): List<HistorialEstadoPedido> {
        val snapshot = orderReference.collection(HISTORY_COLLECTION)
            .orderBy(FIELD_FECHA, Query.Direction.ASCENDING)
            .get()
            .awaitTask()
        return snapshot.documents.mapNotNull { document -> document.toHistorialEstadoPedido() }
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toPedido(
        items: List<DetallePedido>,
        history: List<HistorialEstadoPedido>
    ): Pedido? {
        val estado = estadoPedidoFromFirestore(getString(FIELD_ESTADO)) ?: return null
        val storedTotalCentimos = getLong(FIELD_TOTAL_CENTIMOS) ?: 0L
        val deliveryCentimos = getLong(FIELD_DELIVERY_CENTIMOS) ?: 0L
        val calculatedTotalCentimos = if (items.isEmpty()) {
            storedTotalCentimos
        } else {
            items.sumOf { item -> item.precioUnitarioCentimos * item.cantidad } + deliveryCentimos
        }
        return Pedido(
            id = id,
            clienteId = getString(FIELD_CLIENTE_ID).orEmpty(),
            telefonoEntrega = getString(FIELD_CLIENTE_TELEFONO),
            direccionEntrega = getString(FIELD_DIRECCION),
            referenciaEntrega = getString(FIELD_REFERENCIA),
            metodoPago = MetodoPagoPedido.normalizar(getString(FIELD_METODO_PAGO) ?: MetodoPagoPedido.EFECTIVO),
            observaciones = "",
            observacionCliente = getString(FIELD_OBSERVACION_CLIENTE).orEmpty(),
            detalles = items,
            // El total se calcula desde los items guardados (fuente confiable).
            // Antes se usaba maxOf(guardado, calculado), que ocultaba totales alterados.
            totalCentimos = calculatedTotalCentimos,
            estado = estado,
            repartidorId = getString(FIELD_REPARTIDOR_ID),
            repartidorNombre = getString(FIELD_REPARTIDOR_NOMBRE),
            historial = history,
            solicitudId = null,
            ultimoCambio = history.lastOrNull(),
            fechaCreacionMillis = getTimestamp(FIELD_FECHA_CREACION)?.toDate()?.time
        )
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toDetallePedido(): DetallePedido? {
        val productoId = getString(FIELD_PRODUCTO_ID)?.takeIf { it.isNotBlank() } ?: return null
        val nombre = getString(FIELD_ITEM_NOMBRE)?.takeIf { it.isNotBlank() } ?: return null
        val cantidad = getLong(FIELD_CANTIDAD)?.toInt() ?: return null
        val precio = normalizeFirestoreCentimos(getLong(FIELD_PRECIO_UNITARIO_CENTIMOS) ?: return null)
        return DetallePedido(
            productoId = productoId,
            nombreProducto = nombre,
            cantidad = cantidad,
            precioUnitarioCentimos = precio
        )
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toHistorialEstadoPedido(): HistorialEstadoPedido? {
        val estadoNuevo = estadoPedidoFromFirestore(getString(FIELD_ESTADO_NUEVO)) ?: return null
        return HistorialEstadoPedido(
            estadoAnterior = estadoPedidoFromFirestore(getString(FIELD_ESTADO_ANTERIOR)),
            estadoNuevo = estadoNuevo,
            usuarioId = getString(FIELD_USUARIO_ID).orEmpty(),
            usuarioNombre = getString(FIELD_USUARIO_NOMBRE).orEmpty(),
            rolVisual = getString(FIELD_ROL_VISUAL).orEmpty(),
            observacion = getString(FIELD_OBSERVACION).orEmpty()
        )
    }

    private fun HistorialEstadoPedido.toFirestoreData(): Map<String, Any> {
        return mapOf(
            FIELD_ESTADO_ANTERIOR to (estadoAnterior?.toFirestoreValue() ?: ""),
            FIELD_ESTADO_NUEVO to estadoNuevo.toFirestoreValue(),
            FIELD_USUARIO_ID to usuarioId,
            FIELD_USUARIO_NOMBRE to usuarioNombre,
            FIELD_ROL_VISUAL to rolVisual,
            FIELD_FECHA to FieldValue.serverTimestamp(),
            FIELD_OBSERVACION to observacion
        )
    }

    private fun currentUserIdOrNull(): String? = auth.currentUser?.uid

    private data class ClientProfile(
        val nombre: String,
        val telefono: String
    )

    private data class ActorProfile(
        val nombre: String,
        val rolVisual: String
    )

    private companion object {
        const val USERS_COLLECTION = "usuarios"
        const val ORDERS_COLLECTION = "pedidos"
        const val ITEMS_COLLECTION = "items"
        const val HISTORY_COLLECTION = "historialEstados"
        const val ROL_CLIENTE = "cliente"
        const val INITIAL_HISTORY_OBSERVATION = "Pedido registrado por el cliente"

        const val FIELD_NOMBRE = "nombre"
        const val FIELD_TELEFONO = "telefono"
        const val FIELD_ROL_VISUAL = "rolVisual"

        const val FIELD_CLIENTE_ID = "clienteId"
        const val FIELD_CLIENTE_NOMBRE = "clienteNombre"
        const val FIELD_CLIENTE_TELEFONO = "clienteTelefono"
        const val FIELD_DIRECCION = "direccion"
        const val FIELD_REFERENCIA = "referencia"
        const val FIELD_ESTADO = "estado"
        const val FIELD_TOTAL_CENTIMOS = "totalCentimos"
        const val FIELD_DELIVERY_CENTIMOS = "deliveryCentimos"
        const val FIELD_FECHA_CREACION = "fechaCreacion"
        const val FIELD_FECHA_ACTUALIZACION = "fechaActualizacion"
        const val FIELD_METODO_PAGO = "metodoPago"
        const val FIELD_OBSERVACION_CLIENTE = "observacionCliente"
        const val FIELD_REPARTIDOR_ID = "repartidorId"
        const val FIELD_REPARTIDOR_NOMBRE = "repartidorNombre"
        const val FIELD_FECHA_ASIGNACION = "fechaAsignacion"

        const val FIELD_PRODUCTO_ID = "productoId"
        const val FIELD_ITEM_NOMBRE = "nombre"
        const val FIELD_CANTIDAD = "cantidad"
        const val FIELD_PRECIO_UNITARIO_CENTIMOS = "precioUnitarioCentimos"
        const val FIELD_SUBTOTAL_CENTIMOS = "subtotalCentimos"

        const val FIELD_ESTADO_ANTERIOR = "estadoAnterior"
        const val FIELD_ESTADO_NUEVO = "estadoNuevo"
        const val FIELD_USUARIO_ID = "usuarioId"
        const val FIELD_USUARIO_NOMBRE = "usuarioNombre"
        const val FIELD_FECHA = "fecha"
        const val FIELD_OBSERVACION = "observacion"
    }
}

private fun EstadoPedido.toFirestoreValue(): String = when (this) {
    EstadoPedido.RECIBIDO -> "recibido"
    EstadoPedido.CONFIRMADO -> "confirmado"
    EstadoPedido.EN_PREPARACION -> "en_preparacion"
    EstadoPedido.LISTO_ENTREGA -> "listo_entrega"
    EstadoPedido.EN_CAMINO -> "en_camino"
    EstadoPedido.ENTREGADO -> "entregado"
    EstadoPedido.CANCELADO -> "cancelado"
}

private fun estadoPedidoFromFirestore(value: String?): EstadoPedido? = when (value?.trim()?.lowercase()) {
    "recibido" -> EstadoPedido.RECIBIDO
    "confirmado" -> EstadoPedido.CONFIRMADO
    "en_preparacion" -> EstadoPedido.EN_PREPARACION
    "listo_entrega" -> EstadoPedido.LISTO_ENTREGA
    "en_camino" -> EstadoPedido.EN_CAMINO
    "entregado" -> EstadoPedido.ENTREGADO
    "cancelado" -> EstadoPedido.CANCELADO
    else -> null
}

private fun normalizeFirestoreCentimos(value: Long): Long {
    return if (value in 1L..99L) value * 100L else value
}
