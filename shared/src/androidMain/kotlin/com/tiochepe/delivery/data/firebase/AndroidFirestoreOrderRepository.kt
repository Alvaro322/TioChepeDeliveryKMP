package com.tiochepe.delivery.data.firebase

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateField
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.AccesoDatosEntrega
import com.tiochepe.delivery.domain.model.ConteoPedidos
import com.tiochepe.delivery.domain.model.DatosEntrega
import com.tiochepe.delivery.domain.model.aplicarAccesoEntrega
import com.tiochepe.delivery.domain.model.CursorPedidos
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.HistorialEstadoPedido
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.PaginaPedidos
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.usecase.GenerarResumenItemsUseCase
import com.tiochepe.delivery.domain.usecase.ValidarTransicionEstadoUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.mapLatest
import java.util.Date
import java.util.concurrent.ConcurrentHashMap

class AndroidFirestoreOrderRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val validarTransicionEstado: ValidarTransicionEstadoUseCase = ValidarTransicionEstadoUseCase(),
    private val generarResumenItems: GenerarResumenItemsUseCase = GenerarResumenItemsUseCase()
) : OrderRepository {
    override fun observeMyOrders(): Flow<AppResult<List<Pedido>>> = flow {
        val userId = currentUserIdOrNull()
        if (userId == null) {
            emit(AppResult.Failure(AppError.SessionExpired))
        } else {
            emitAll(
                observeQuery(firestore.collection(ORDERS_COLLECTION).whereEqualTo(FIELD_CLIENTE_ID, userId))
                    .conAccesoEntrega(RolUsuario.CLIENTE, userId)
            )
        }
    }

    override fun observeOrdersForRole(role: RolUsuario): Flow<AppResult<List<Pedido>>> = flow {
        when (role) {
            RolUsuario.CLIENTE -> {
                val userId = currentUserIdOrNull()
                if (userId == null) {
                    emit(AppResult.Failure(AppError.SessionExpired))
                } else {
                    emitAll(
                        observeQuery(firestore.collection(ORDERS_COLLECTION).whereEqualTo(FIELD_CLIENTE_ID, userId))
                            .conAccesoEntrega(role, userId)
                    )
                }
            }
            RolUsuario.RECEPCION -> emitAll(
                observeQuery(queryByStatuses(listOf(EstadoPedido.RECIBIDO)))
                    .conAccesoEntrega(role, currentUserIdOrNull())
            )
            RolUsuario.COCINA -> emitAll(
                observeQuery(queryByStatuses(listOf(EstadoPedido.CONFIRMADO, EstadoPedido.EN_PREPARACION)))
                    .conAccesoEntrega(role, currentUserIdOrNull())
            )
            RolUsuario.REPARTIDOR -> {
                val userId = currentUserIdOrNull()
                if (userId == null) {
                    emit(AppResult.Failure(AppError.SessionExpired))
                } else {
                    emitAll(observeRepartidorOrders(userId).conAccesoEntrega(role, userId))
                }
            }
            RolUsuario.ADMIN -> emitAll(
                observeQuery(firestore.collection(ORDERS_COLLECTION)).conAccesoEntrega(role, currentUserIdOrNull())
            )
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
                val resumen = generarResumenItems(order.detalles)
                val orderData = mapOf(
                    FIELD_CLIENTE_ID to userId,
                    FIELD_CLIENTE_NOMBRE to clientProfile.nombre,
                    FIELD_ESTADO to EstadoPedido.RECIBIDO.toFirestoreValue(),
                    FIELD_TOTAL_CENTIMOS to order.totalCentimos,
                    FIELD_DELIVERY_CENTIMOS to deliveryCentimos,
                    FIELD_METODO_PAGO to metodoPago,
                    FIELD_OBSERVACION_CLIENTE to order.observacionCliente.trim(),
                    FIELD_RESUMEN_ITEMS to resumen.texto,
                    FIELD_CANTIDAD_ITEMS to resumen.cantidad,
                    FIELD_FECHA_CREACION to FieldValue.serverTimestamp(),
                    FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp()
                )

                // M5: telefono, direccion y referencia van en pedidos/{id}/privado/entrega (cocina no lo lee).
                val datosEntrega = DatosEntrega(
                    telefono = clientProfile.telefono,
                    direccion = order.direccionEntrega.orEmpty().trim(),
                    referencia = order.referenciaEntrega.orEmpty().trim(),
                    ubicacion = order.ubicacionEntrega
                )

                val batch = firestore.batch()
                batch.set(orderReference, orderData)
                batch.set(entregaReference(orderReference), datosEntrega.toFirestoreData())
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
                        telefonoEntrega = datosEntrega.telefono,
                        direccionEntrega = datosEntrega.direccion,
                        referenciaEntrega = datosEntrega.referencia,
                        ubicacionEntrega = datosEntrega.ubicacion,
                        estado = EstadoPedido.RECIBIDO,
                        metodoPago = metodoPago,
                        observacionCliente = order.observacionCliente.trim(),
                        historial = listOf(initialHistory),
                        ultimoCambio = initialHistory,
                        resumenItems = resumen.texto,
                        cantidadItems = resumen.cantidad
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
     * El reporte necesita los items (top de productos): se leen en paralelo y sin historial.
     */
    override suspend fun consultarPedidosPorFecha(desdeMillis: Long, hastaMillis: Long): AppResult<List<Pedido>> = try {
        val snapshot = firestore.collection(ORDERS_COLLECTION)
            .whereGreaterThanOrEqualTo(FIELD_FECHA_CREACION, Timestamp(Date(desdeMillis)))
            .whereLessThan(FIELD_FECHA_CREACION, Timestamp(Date(hastaMillis)))
            .orderBy(FIELD_FECHA_CREACION, Query.Direction.DESCENDING)
            .get()
            .awaitTask()
        AppResult.Success(loadOrdersWithItems(snapshot.documents))
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    /**
     * Detalle: 1 lectura del pedido + items + historial en paralelo. Solo al abrir el detalle.
     * M5: privado/entrega se lee en paralelo solo si el rol puede verlo (cocina nunca lo pide).
     */
    override suspend fun obtenerDetallePedido(orderId: String, rol: RolUsuario): AppResult<Pedido> = try {
        val orderReference = firestore.collection(ORDERS_COLLECTION).document(orderId)
        val snapshot = orderReference.get().awaitTask()
        val base = if (snapshot.exists()) snapshot.toPedido() else null
        if (base == null) {
            AppResult.Failure(AppError.NotFound("pedido"))
        } else {
            val userId = currentUserIdOrNull()
            coroutineScope {
                val items = async { loadItems(orderReference) }
                val history = async { loadHistory(orderReference) }
                val entrega = async {
                    if (AccesoDatosEntrega.puedeLeer(rol, base, userId)) loadDatosEntrega(orderReference) else null
                }
                val pedido = snapshot.toPedido(items.await(), history.await())
                    ?.aplicarAccesoEntrega(rol, userId, entrega.await())
                if (pedido == null) AppResult.Failure(AppError.NotFound("pedido")) else AppResult.Success(pedido)
            }
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    /**
     * orderBy(fechaCreacion desc) + orderBy(__name__ desc) + limit: lo cubre el indice automatico
     * de campo unico. El cursor guarda la fecha exacta (segundos + nanos) y el id para startAfter.
     */
    override suspend fun consultarPedidosAdmin(limite: Int, despuesDe: CursorPedidos?): AppResult<PaginaPedidos> = try {
        var query = firestore.collection(ORDERS_COLLECTION)
            .orderBy(FIELD_FECHA_CREACION, Query.Direction.DESCENDING)
            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)
        if (despuesDe != null) {
            query = query.startAfter(Timestamp(despuesDe.fechaSegundos, despuesDe.fechaNanos), despuesDe.pedidoId)
        }
        val documents = query.limit(limite.toLong()).get().awaitTask().documents
        val cursor = documents.lastOrNull()?.let { last ->
            last.getTimestamp(FIELD_FECHA_CREACION)?.let { fecha ->
                CursorPedidos(pedidoId = last.id, fechaSegundos = fecha.seconds, fechaNanos = fecha.nanoseconds)
            }
        }
        AppResult.Success(
            PaginaPedidos(
                pedidos = documents.mapNotNull { document -> document.toPedido() },
                cursor = cursor,
                hayMas = documents.size >= limite && cursor != null
            )
        )
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    /**
     * Agregaciones en el servidor: count() total, count() por estado y sum(totalCentimos) de entregados.
     * Se cobran por entradas de indice (1 lectura por cada 1000), no 1 lectura por pedido.
     */
    override suspend fun contarPedidosAdmin(): AppResult<ConteoPedidos> = try {
        val orders = firestore.collection(ORDERS_COLLECTION)
        val ventasField = AggregateField.sum(FIELD_TOTAL_CENTIMOS)
        coroutineScope {
            val total = async { orders.count().get(AggregateSource.SERVER).awaitTask().count }
            val porEstado = EstadoPedido.entries.map { estado ->
                async {
                    val cantidad = orders.whereEqualTo(FIELD_ESTADO, estado.toFirestoreValue())
                        .count()
                        .get(AggregateSource.SERVER)
                        .awaitTask()
                        .count
                    estado to cantidad.toInt()
                }
            }
            val ventas = async {
                val snapshot = orders.whereEqualTo(FIELD_ESTADO, EstadoPedido.ENTREGADO.toFirestoreValue())
                    .aggregate(ventasField)
                    .get(AggregateSource.SERVER)
                    .awaitTask()
                (snapshot.get(ventasField) as? Number)?.toLong() ?: 0L
            }
            AppResult.Success(
                ConteoPedidos(
                    totalPedidos = total.await().toInt(),
                    cantidadPorEstado = porEstado.awaitAll().toMap(),
                    ventasEntregadasCentimos = ventas.await()
                )
            )
        }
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
     * Escucha la consulta en tiempo real. Cada snapshot se mapea solo con el documento del pedido
     * (resumenItems para la tarjeta): no se leen items ni historial por pedido.
     * El listener se elimina en awaitClose cuando la pantalla deja de observar.
     */
    private fun observeQuery(query: Query): Flow<AppResult<List<Pedido>>> = callbackFlow {
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(AppResult.Failure(AndroidFirebaseErrorMapper.map(error)))
                close()
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            val orders: AppResult<List<Pedido>> = try {
                AppResult.Success(sortByNewest(snapshot.documents).mapNotNull { document -> document.toPedido() })
            } catch (throwable: Throwable) {
                AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
            }
            trySend(orders)
        }
        awaitClose { registration.remove() }
    }

    /**
     * M5: deja en cada pedido de la lista solo los datos de entrega que el rol puede ver.
     * Recepcion y repartidor leen privado/entrega (con cache, porque el documento no cambia);
     * cliente, cocina y admin no lo leen en las listas.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun Flow<AppResult<List<Pedido>>>.conAccesoEntrega(
        rol: RolUsuario,
        userId: String?
    ): Flow<AppResult<List<Pedido>>> = mapLatest { result ->
        when (result) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(
                coroutineScope {
                    result.data.map { pedido ->
                        async {
                            val privado = if (
                                AccesoDatosEntrega.seLeeEnLista(rol) &&
                                AccesoDatosEntrega.puedeLeer(rol, pedido, userId)
                            ) {
                                datosEntregaEnCache(pedido.id, userId)
                            } else {
                                null
                            }
                            pedido.aplicarAccesoEntrega(rol, userId, privado)
                        }
                    }.awaitAll()
                }
            )
        }
    }

    /**
     * El subdocumento no se modifica despues de crearse (reglas: update false), por eso se guarda
     * en memoria por usuario y pedido. Si la lectura falla no se guarda y quedan los campos viejos.
     */
    private suspend fun datosEntregaEnCache(orderId: String, userId: String?): DatosEntrega? {
        val clave = "${userId.orEmpty()}/$orderId"
        cacheEntrega[clave]?.let { guardado -> return guardado.datos }
        return try {
            val datos = loadDatosEntrega(firestore.collection(ORDERS_COLLECTION).document(orderId))
            cacheEntrega[clave] = EntregaEnCache(datos)
            datos
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            null
        }
    }

    /** null si el subdocumento no existe (pedido antiguo) o si las reglas lo niegan. */
    private suspend fun loadDatosEntrega(orderReference: DocumentReference): DatosEntrega? = try {
        val snapshot = entregaReference(orderReference).get().awaitTask()
        if (!snapshot.exists()) {
            null
        } else {
            DatosEntrega(
                telefono = snapshot.getString(FIELD_CLIENTE_TELEFONO).orEmpty(),
                direccion = snapshot.getString(FIELD_DIRECCION).orEmpty(),
                referencia = snapshot.getString(FIELD_REFERENCIA).orEmpty(),
                ubicacion = leerUbicacion(snapshot)
            )
        }
    } catch (denied: FirebaseFirestoreException) {
        if (denied.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw denied
    }

    private fun entregaReference(orderReference: DocumentReference): DocumentReference =
        orderReference.collection(PRIVATE_COLLECTION).document(DELIVERY_DOCUMENT)

    /** M11A: lat/lng solo se escriben si el cliente marco el punto (las reglas aceptan ambos o ninguno). */
    private fun DatosEntrega.toFirestoreData(): Map<String, Any> = buildMap {
        put(FIELD_CLIENTE_TELEFONO, telefono)
        put(FIELD_DIRECCION, direccion)
        put(FIELD_REFERENCIA, referencia)
        ubicacion?.let { punto ->
            put(FIELD_LAT, punto.lat)
            put(FIELD_LNG, punto.lng)
        }
    }

    /** getDouble convierte tambien enteros guardados como number; si falta uno, no hay ubicacion. */
    private fun leerUbicacion(snapshot: DocumentSnapshot): UbicacionEntrega? {
        val lat = snapshot.getDouble(FIELD_LAT) ?: return null
        val lng = snapshot.getDouble(FIELD_LNG) ?: return null
        return UbicacionEntrega(lat, lng)
    }

    private fun sortByNewest(documents: List<DocumentSnapshot>): List<DocumentSnapshot> = documents.sortedWith(
        compareByDescending<DocumentSnapshot> { document ->
            document.getTimestamp(FIELD_FECHA_CREACION)?.toDate()?.time ?: 0L
        }.thenBy { document -> document.id }
    )

    /** Solo para el reporte: items de cada pedido en paralelo (sin historial). */
    private suspend fun loadOrdersWithItems(documents: List<DocumentSnapshot>): List<Pedido> = coroutineScope {
        sortByNewest(documents)
            .map { document -> async { document.toPedido(loadItems(document.reference)) } }
            .awaitAll()
            .filterNotNull()
    }

    private suspend fun loadItems(orderReference: DocumentReference): List<DetallePedido> =
        orderReference.collection(ITEMS_COLLECTION).get().awaitTask()
            .documents
            .mapNotNull { item -> item.toDetallePedido() }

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

    private suspend fun loadHistory(orderReference: DocumentReference): List<HistorialEstadoPedido> {
        val snapshot = orderReference.collection(HISTORY_COLLECTION)
            .orderBy(FIELD_FECHA, Query.Direction.ASCENDING)
            .get()
            .awaitTask()
        return snapshot.documents.mapNotNull { document -> document.toHistorialEstadoPedido() }
    }

    /**
     * Sin items (listas) el total es el guardado en el pedido; con items (detalle/reporte)
     * se recalcula desde los items, que son la fuente confiable.
     */
    private fun DocumentSnapshot.toPedido(
        items: List<DetallePedido> = emptyList(),
        history: List<HistorialEstadoPedido> = emptyList()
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
            // Campos viejos: solo existen en pedidos anteriores a M5 (los nuevos usan privado/entrega).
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
            fechaCreacionMillis = getTimestamp(FIELD_FECHA_CREACION)?.toDate()?.time,
            // Pedidos antiguos no tienen estos campos: quedan null y la tarjeta invita a abrir el detalle.
            resumenItems = getString(FIELD_RESUMEN_ITEMS)?.takeIf { it.isNotBlank() },
            cantidadItems = getLong(FIELD_CANTIDAD_ITEMS)?.toInt()
        )
    }

    private fun DocumentSnapshot.toDetallePedido(): DetallePedido? {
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

    private fun DocumentSnapshot.toHistorialEstadoPedido(): HistorialEstadoPedido? {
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

    private class EntregaEnCache(val datos: DatosEntrega?)

    private val cacheEntrega = ConcurrentHashMap<String, EntregaEnCache>()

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
        const val PRIVATE_COLLECTION = "privado"
        const val DELIVERY_DOCUMENT = "entrega"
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
        const val FIELD_LAT = "lat"
        const val FIELD_LNG = "lng"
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
        const val FIELD_RESUMEN_ITEMS = "resumenItems"
        const val FIELD_CANTIDAD_ITEMS = "cantidadItems"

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
