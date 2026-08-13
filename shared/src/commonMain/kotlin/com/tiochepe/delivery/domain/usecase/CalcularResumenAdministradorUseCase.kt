package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.ResumenAdministrador

class CalcularResumenAdministradorUseCase {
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
}
