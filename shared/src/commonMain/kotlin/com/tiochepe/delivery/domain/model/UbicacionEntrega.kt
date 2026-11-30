package com.tiochepe.delivery.domain.model

/**
 * M11A: punto de entrega marcado por el cliente (opcional). En Firestore se guarda como
 * lat/lng (number) dentro de pedidos/{id}/privado/entrega, con las mismas reglas de lectura
 * que telefono y direccion.
 */
data class UbicacionEntrega(
    val lat: Double,
    val lng: Double
)
