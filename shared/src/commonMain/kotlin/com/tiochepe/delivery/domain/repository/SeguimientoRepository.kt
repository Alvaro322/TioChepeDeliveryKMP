package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.SeguimientoPedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega
import kotlinx.coroutines.flow.Flow

/**
 * M11B: seguimiento en vivo del repartidor (seguimiento/{pedidoId}).
 * Escribe solo el repartidor asignado mientras el pedido esta en_camino; leen el cliente dueno y el admin.
 */
interface SeguimientoRepository {
    /** Guarda la posicion en cada pedido de [pedidoIds] (finalizado = false). */
    suspend fun publicarUbicacion(
        pedidoIds: Set<String>,
        ubicacion: UbicacionEntrega,
        precisionMetros: Double
    ): AppResult<Unit>

    /** Marca el seguimiento del pedido como finalizado. Si nunca se publico, no hace nada. */
    suspend fun finalizarSeguimiento(pedidoId: String): AppResult<Unit>

    /** Finaliza todos los pedidos que este dispositivo estaba compartiendo (cierre de sesion). */
    suspend fun finalizarSeguimientosActivos(): AppResult<Unit>

    /** Ultima posicion del repartidor; Success(null) si aun no hay datos. */
    fun observarSeguimiento(pedidoId: String): Flow<AppResult<SeguimientoPedido?>>
}
