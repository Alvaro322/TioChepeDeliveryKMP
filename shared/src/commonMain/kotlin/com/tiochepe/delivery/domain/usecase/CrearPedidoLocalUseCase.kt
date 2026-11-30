package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.DetallePedido
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.domain.model.ItemCarrito
import com.tiochepe.delivery.domain.model.MetodoPagoPedido
import com.tiochepe.delivery.domain.model.Pedido
import com.tiochepe.delivery.domain.model.UbicacionEntrega

class CrearPedidoLocalUseCase(
    private val validarPedidoVacio: ValidarPedidoVacioUseCase = ValidarPedidoVacioUseCase(),
    private val calcularTotalPedido: CalcularTotalPedidoUseCase = CalcularTotalPedidoUseCase(),
    private val validarUbicacion: ValidarUbicacionUseCase = ValidarUbicacionUseCase()
) {
    operator fun invoke(
        carrito: List<ItemCarrito>,
        clienteId: String,
        solicitudId: String,
        direccionEntrega: String = "Direcci\u00F3n pendiente",
        referenciaEntrega: String = "Sin referencia",
        metodoPago: String = MetodoPagoPedido.EFECTIVO,
        observacionCliente: String = "",
        ubicacionEntrega: UbicacionEntrega? = null
    ): AppResult<Pedido> {
        val validation = validarPedidoVacio(carrito)
        if (validation is AppResult.Failure) return validation
        // M11A: la ubicacion es opcional; si viene, debe estar en rango (igual que firestore.rules).
        if (ubicacionEntrega != null) {
            val ubicacionValida = validarUbicacion(ubicacionEntrega)
            if (ubicacionValida is AppResult.Failure) return ubicacionValida
        }
        if (direccionEntrega.trim().isBlank()) {
            return AppResult.Failure(AppError.Validation("Ingresa la direcci\u00F3n de entrega."))
        }
        val metodoPagoNormalizado = MetodoPagoPedido.normalizar(metodoPago)
        if (!MetodoPagoPedido.esValido(metodoPagoNormalizado)) {
            return AppResult.Failure(AppError.Validation("Selecciona un método de pago válido."))
        }
        if (carrito.any { item -> item.cantidad <= 0 }) {
            return AppResult.Failure(AppError.InvalidQuantity)
        }

        val detalles = carrito.map { item ->
            DetallePedido(
                productoId = item.producto.id,
                nombreProducto = item.producto.nombre,
                cantidad = item.cantidad,
                precioUnitarioCentimos = item.producto.precioCentimos
            )
        }

        return AppResult.Success(
            Pedido(
                id = "",
                clienteId = clienteId,
                telefonoEntrega = null,
                direccionEntrega = direccionEntrega.trim(),
                referenciaEntrega = referenciaEntrega.trim(),
                ubicacionEntrega = ubicacionEntrega,
                metodoPago = metodoPagoNormalizado,
                observaciones = "Pedido registrado desde la app",
                observacionCliente = observacionCliente.trim(),
                detalles = detalles,
                totalCentimos = calcularTotalPedido(carrito),
                estado = EstadoPedido.RECIBIDO,
                repartidorId = null,
                solicitudId = solicitudId
            )
        )
    }
}
