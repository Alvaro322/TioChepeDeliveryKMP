package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.ConteoPedidos
import com.tiochepe.delivery.domain.model.CursorPedidos
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.PaginaPedidos
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.RolUsuario
import kotlinx.coroutines.flow.Flow

interface OrderRepository {
    /**
     * Las listas traen solo el documento del pedido: detalles e historial llegan vacios.
     * Para mostrar productos se usa resumenItems; el detalle completo se pide con [obtenerDetallePedido].
     */
    fun observeMyOrders(): Flow<AppResult<List<Pedido>>>

    fun observeOrdersForRole(role: RolUsuario): Flow<AppResult<List<Pedido>>>

    suspend fun createOrder(order: Pedido): AppResult<Pedido>

    suspend fun changeStatus(orderId: String, nextStatus: EstadoPedido): AppResult<Unit>

    /**
     * Lectura unica del pedido con sus items e historial (se usa al abrir el detalle).
     * M5: lee pedidos/{id}/privado/entrega solo si [rol] puede verlo (ver AccesoDatosEntrega);
     * si el subdocumento no existe (pedido antiguo) usa los campos viejos del pedido.
     */
    suspend fun obtenerDetallePedido(orderId: String, rol: RolUsuario): AppResult<Pedido>

    /**
     * Admin: pedidos por fechaCreacion descendente, de [limite] en [limite].
     * [despuesDe] null = primera pagina.
     */
    suspend fun consultarPedidosAdmin(limite: Int, despuesDe: CursorPedidos?): AppResult<PaginaPedidos>

    /** Admin: totales calculados con agregaciones (count/sum) sin descargar los pedidos. */
    suspend fun contarPedidosAdmin(): AppResult<ConteoPedidos>

    /**
     * Lectura unica (sin listener) de los pedidos con fechaCreacion en [desdeMillis, hastaMillis).
     * Solo para admin: el filtro se hace en Firestore, no en el telefono. Incluye items (para el reporte).
     */
    suspend fun consultarPedidosPorFecha(desdeMillis: Long, hastaMillis: Long): AppResult<List<Pedido>>
}
