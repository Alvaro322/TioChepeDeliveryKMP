package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.ConteoPedidos
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.PaginaPedidos
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.ResumenAdministrador

class CalcularResumenAdministradorUseCase {
    /** Calcula todo a partir de una lista ya cargada (se mantiene para pruebas y datos locales). */
    operator fun invoke(pedidos: List<Pedido>, productos: List<Producto>): ResumenAdministrador {
        val cantidades = EstadoPedido.entries.associateWith { estado ->
            pedidos.count { it.estado == estado }
        }
        val ventas = pedidos
            .filter { it.estado == EstadoPedido.ENTREGADO }
            .sumOf { it.totalCentimos }

        return ResumenAdministrador(
            totalPedidos = pedidos.size,
            cantidadPorEstado = cantidades,
            ventasEntregadasCentimos = ventas,
            productosDisponibles = productos.filter { it.disponible },
            ultimosCambios = pedidos.mapNotNull { it.ultimoCambio },
            ultimosPedidos = pedidos.take(5)
        )
    }

    /**
     * Dashboard del admin: los totales vienen de agregaciones del servidor (todos los pedidos)
     * y la lista es solo la primera pagina.
     */
    operator fun invoke(
        conteo: ConteoPedidos,
        pagina: PaginaPedidos,
        productos: List<Producto>
    ): ResumenAdministrador = ResumenAdministrador(
        totalPedidos = conteo.totalPedidos,
        cantidadPorEstado = EstadoPedido.entries.associateWith { estado -> conteo.cantidadPorEstado[estado] ?: 0 },
        ventasEntregadasCentimos = conteo.ventasEntregadasCentimos,
        productosDisponibles = productos.filter { it.disponible },
        ultimosCambios = pagina.pedidos.mapNotNull { it.ultimoCambio },
        ultimosPedidos = pagina.pedidos,
        cursorPedidos = pagina.cursor,
        hayMasPedidos = pagina.hayMas
    )
}
