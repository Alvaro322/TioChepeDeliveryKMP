package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import kotlinx.coroutines.flow.Flow

interface OrderRepository {
    fun observeMyOrders(): Flow<AppResult<List<Pedido>>>

    fun observeOrdersForRole(role: RolUsuario): Flow<AppResult<List<Pedido>>>

    suspend fun createOrder(order: Pedido): AppResult<Pedido>

    suspend fun changeStatus(orderId: String, nextStatus: EstadoPedido): AppResult<Unit>

    /**
     * Lectura unica (sin listener) de los pedidos con fechaCreacion en [desdeMillis, hastaMillis).
     * Solo para admin: el filtro se hace en Firestore, no en el telefono.
     */
    suspend fun consultarPedidosPorFecha(desdeMillis: Long, hastaMillis: Long): AppResult<List<Pedido>>
}
