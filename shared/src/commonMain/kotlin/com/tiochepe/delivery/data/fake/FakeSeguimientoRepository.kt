package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.SeguimientoPedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import com.tiochepe.delivery.domain.repository.SeguimientoRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * M11B: seguimiento en memoria (iOS y pruebas). [puedeEscribir] imita la regla de firestore.rules
 * (repartidor asignado y pedido en_camino); [ahoraMillis] hace de serverTimestamp.
 */
@OptIn(ExperimentalTime::class)
class FakeSeguimientoRepository(
    private val ahoraMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    var puedeEscribir: (pedidoId: String) -> Boolean = { true }
) : SeguimientoRepository {
    private val datos = MutableStateFlow<Map<String, SeguimientoPedido>>(emptyMap())
    private val activos = mutableSetOf<String>()

    /** Error forzado para pruebas (p. ej. NoConnection). */
    var errorForzado: AppError? = null

    /** Pedidos que este dispositivo esta compartiendo ahora mismo. */
    val pedidosActivos: Set<String> get() = activos.toSet()

    fun seguimiento(pedidoId: String): SeguimientoPedido? = datos.value[pedidoId]

    override suspend fun publicarUbicacion(
        pedidoIds: Set<String>,
        ubicacion: UbicacionEntrega,
        precisionMetros: Double
    ): AppResult<Unit> {
        errorForzado?.let { return AppResult.Failure(it) }
        val permitidos = pedidoIds.filter(puedeEscribir)
        if (permitidos.isEmpty()) return AppResult.Failure(AppError.PermissionDenied)
        val ahora = ahoraMillis()
        datos.update { actual ->
            actual + permitidos.associateWith { id ->
                SeguimientoPedido(
                    pedidoId = id,
                    ubicacion = ubicacion,
                    precisionMetros = precisionMetros,
                    fechaActualizacionMillis = ahora,
                    finalizado = false
                )
            }
        }
        activos += permitidos
        return AppResult.Success(Unit)
    }

    override suspend fun finalizarSeguimiento(pedidoId: String): AppResult<Unit> {
        errorForzado?.let { return AppResult.Failure(it) }
        activos -= pedidoId
        val actual = datos.value[pedidoId] ?: return AppResult.Success(Unit)
        if (!puedeEscribir(pedidoId)) return AppResult.Failure(AppError.PermissionDenied)
        datos.update { it + (pedidoId to actual.copy(finalizado = true, fechaActualizacionMillis = ahoraMillis())) }
        return AppResult.Success(Unit)
    }

    override suspend fun finalizarSeguimientosActivos(): AppResult<Unit> {
        var resultado: AppResult<Unit> = AppResult.Success(Unit)
        activos.toList().forEach { pedidoId ->
            val parcial = finalizarSeguimiento(pedidoId)
            if (parcial is AppResult.Failure) resultado = parcial
        }
        return resultado
    }

    override fun observarSeguimiento(pedidoId: String): Flow<AppResult<SeguimientoPedido?>> =
        datos.map { mapa -> mapa[pedidoId] }
            .distinctUntilChanged()
            .map { seguimiento -> AppResult.Success(seguimiento) }
}
