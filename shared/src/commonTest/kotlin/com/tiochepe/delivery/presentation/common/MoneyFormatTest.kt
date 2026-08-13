package com.tiochepe.delivery.presentation.common

import com.tiochepe.delivery.domain.model.Producto
import kotlin.test.Test
import kotlin.test.assertEquals

class MoneyFormatTest {
    @Test
    fun formatea_centimos_como_soles_con_dos_decimales() {
        assertEquals("S/ 15.00", 1500L.asSoles())
        assertEquals("S/ 28.00", 2800L.asSoles())
        assertEquals("S/ 8.00", 800L.asSoles())
        assertEquals("S/ 0.05", 5L.asSoles())
    }

    @Test
    fun producto_ui_mantiene_precio_en_centimos() {
        val product = Producto(
            id = "pollo-medio",
            nombre = "1/2 Pollo a la Brasa",
            descripcion = "Con papas fritas",
            precioCentimos = 2800L,
            categoria = "Pollos",
            disponible = true
        ).toUi()

        assertEquals(2800L, product.precioCentimos)
        assertEquals("S/ 28.00", product.precioTexto)
    }
}
