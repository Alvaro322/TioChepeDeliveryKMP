package com.tiochepe.delivery.data.firebase

import kotlin.test.Test
import kotlin.test.assertEquals

/** M9: una sola normalizacion de precios para pedidos y productos. */
class FirestoreCentimosTest {
    @Test
    fun valores_de_1_a_99_se_leen_como_soles_antiguos() {
        assertEquals(100L, normalizeFirestoreCentimos(1L))
        assertEquals(9900L, normalizeFirestoreCentimos(99L))
    }

    @Test
    fun cero_y_valores_en_centimos_no_cambian() {
        assertEquals(0L, normalizeFirestoreCentimos(0L))
        assertEquals(100L, normalizeFirestoreCentimos(100L))
        assertEquals(1800L, normalizeFirestoreCentimos(1800L))
    }
}
