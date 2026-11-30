package com.tiochepe.delivery.data.firebase

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.SeguimientoPedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.repository.SeguimientoRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Collections

/**
 * M11B: seguimiento/{pedidoId} con lat, lng, precision, fechaActualizacion (serverTimestamp) y finalizado.
 * firestore.rules: escribe solo el repartidor asignado con el pedido en_camino; leen el cliente dueno y el admin.
 * La app y SeguimientoUbicacionService comparten la misma instancia (AndroidFirebaseDependencies).
 */
class AndroidFirestoreSeguimientoRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : SeguimientoRepository {
    private val activos: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private fun documento(pedidoId: String) = firestore.collection(SEGUIMIENTO_COLLECTION).document(pedidoId)

    override suspend fun publicarUbicacion(
        pedidoIds: Set<String>,
        ubicacion: UbicacionEntrega,
        precisionMetros: Double
    ): AppResult<Unit> {
        val datos = mapOf(
            FIELD_LAT to ubicacion.lat,
            FIELD_LNG to ubicacion.lng,
            FIELD_PRECISION to precisionMetros,
            FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp(),
            FIELD_FINALIZADO to false
        )
        // Cada pedido por separado: si uno ya no esta en_camino, los demas siguen recibiendo la posicion.
        val resultados = coroutineScope {
            pedidoIds.map { pedidoId ->
                async {
                    try {
                        documento(pedidoId).set(datos).awaitTask()
                        activos += pedidoId
                        null
                    } catch (throwable: Throwable) {
                        AndroidFirebaseErrorMapper.map(throwable)
                    }
                }
            }.awaitAll()
        }
        val errores = resultados.filterNotNull()
        return if (errores.size == pedidoIds.size && errores.isNotEmpty()) {
            AppResult.Failure(errores.first())
        } else {
            AppResult.Success(Unit)
        }
    }

    override suspend fun finalizarSeguimiento(pedidoId: String): AppResult<Unit> = try {
        activos -= pedidoId
        documento(pedidoId).update(
            mapOf(
                FIELD_FINALIZADO to true,
                FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp()
            )
        ).awaitTask()
        AppResult.Success(Unit)
    } catch (error: FirebaseFirestoreException) {
        // Nunca se publico la posicion de este pedido: no hay nada que finalizar.
        if (error.code == FirebaseFirestoreException.Code.NOT_FOUND) {
            AppResult.Success(Unit)
        } else {
            AppResult.Failure(AndroidFirebaseErrorMapper.map(error))
        }
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun finalizarSeguimientosActivos(): AppResult<Unit> {
        var resultado: AppResult<Unit> = AppResult.Success(Unit)
        activos.toList().forEach { pedidoId ->
            val parcial = finalizarSeguimiento(pedidoId)
            if (parcial is AppResult.Failure) resultado = parcial
        }
        return resultado
    }

    override fun observarSeguimiento(pedidoId: String): Flow<AppResult<SeguimientoPedido?>> = callbackFlow {
        val registro = documento(pedidoId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(AppResult.Failure(AndroidFirebaseErrorMapper.map(error)))
                close()
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            trySend(AppResult.Success(snapshot.toSeguimiento(pedidoId)))
        }
        awaitClose { registro.remove() }
    }

    private fun DocumentSnapshot.toSeguimiento(pedidoId: String): SeguimientoPedido? {
        if (!exists()) return null
        val lat = getDouble(FIELD_LAT) ?: return null
        val lng = getDouble(FIELD_LNG) ?: return null
        return SeguimientoPedido(
            pedidoId = pedidoId,
            ubicacion = UbicacionEntrega(lat, lng),
            precisionMetros = getDouble(FIELD_PRECISION) ?: 0.0,
            fechaActualizacionMillis = getTimestamp(FIELD_FECHA_ACTUALIZACION)?.toDate()?.time,
            finalizado = getBoolean(FIELD_FINALIZADO) ?: false
        )
    }

    private companion object {
        const val SEGUIMIENTO_COLLECTION = "seguimiento"
        const val FIELD_LAT = "lat"
        const val FIELD_LNG = "lng"
        const val FIELD_PRECISION = "precision"
        const val FIELD_FECHA_ACTUALIZACION = "fechaActualizacion"
        const val FIELD_FINALIZADO = "finalizado"
    }
}
