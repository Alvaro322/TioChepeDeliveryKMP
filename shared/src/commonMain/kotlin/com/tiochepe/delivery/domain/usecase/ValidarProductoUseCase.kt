package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.ErroresProducto
import com.tiochepe.delivery.domain.model.Producto

class ValidarProductoUseCase {
    operator fun invoke(producto: Producto): ErroresProducto = ErroresProducto(
        nombre = if (producto.nombre.isBlank()) MENSAJE_NOMBRE else null,
        precio = if (producto.precioCentimos < PRECIO_MINIMO_CENTIMOS) MENSAJE_PRECIO else null,
        categoria = if (producto.categoria.isBlank()) MENSAJE_CATEGORIA else null
    )

    companion object {
        /**
         * Minimo S/ 1.00: el repositorio Android interpreta valores 1..99 como soles antiguos
         * (normalizeFirestoreCentimos), asi que un precio menor se leeria multiplicado por 100.
         */
        const val PRECIO_MINIMO_CENTIMOS = 100L
        const val MENSAJE_NOMBRE = "El nombre es obligatorio."
        const val MENSAJE_PRECIO = "El precio debe ser de al menos S/ 1.00."
        const val MENSAJE_CATEGORIA = "La categor\u00EDa es obligatoria."
    }
}
