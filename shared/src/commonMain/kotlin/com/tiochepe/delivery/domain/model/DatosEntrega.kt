package com.tiochepe.delivery.domain.model

/**
 * M5: datos sensibles del cliente. En Firestore viven en pedidos/{id}/privado/entrega,
 * separados del documento del pedido (que tambien lee cocina).
 */
data class DatosEntrega(
    val telefono: String,
    val direccion: String,
    val referencia: String,
    /** M11A: punto marcado en el mapa (lat/lng en el mismo documento). Null si el cliente no lo marco. */
    val ubicacion: UbicacionEntrega? = null
)

/**
 * Misma regla que firestore.rules para leer pedidos/{id}/privado/entrega.
 * Los repositorios la usan para no pedir el documento cuando las reglas lo rechazarian
 * y para no entregar datos de pedidos antiguos (campos viejos) a quien no corresponde.
 */
object AccesoDatosEntrega {
    fun puedeLeer(rol: RolUsuario, pedido: Pedido, usuarioId: String?): Boolean = when (rol) {
        RolUsuario.CLIENTE -> usuarioId != null && pedido.clienteId == usuarioId
        RolUsuario.RECEPCION -> pedido.estado == EstadoPedido.RECIBIDO
        RolUsuario.REPARTIDOR -> !usuarioId.isNullOrBlank() && pedido.repartidorId == usuarioId
        RolUsuario.ADMIN -> true
        RolUsuario.COCINA -> false
    }

    /**
     * En las listas (tiempo real) solo se lee el subdocumento para los roles que lo necesitan
     * en la tarjeta: recepcion (para confirmar) y repartidor (para entregar). Cliente y admin
     * lo ven al abrir el detalle.
     */
    fun seLeeEnLista(rol: RolUsuario): Boolean = rol == RolUsuario.RECEPCION || rol == RolUsuario.REPARTIDOR
}

fun Pedido.conDatosEntrega(datos: DatosEntrega): Pedido = copy(
    telefonoEntrega = datos.telefono,
    direccionEntrega = datos.direccion,
    referenciaEntrega = datos.referencia,
    ubicacionEntrega = datos.ubicacion
)

fun Pedido.sinDatosEntrega(): Pedido = copy(
    telefonoEntrega = null,
    direccionEntrega = null,
    referenciaEntrega = null,
    ubicacionEntrega = null
)

/**
 * Deja en el pedido solo lo que el rol puede ver: si puede leer y hay subdocumento, lo usa;
 * si puede leer y no hay subdocumento (pedido antiguo), conserva los campos viejos;
 * si no puede leer, borra los datos de entrega.
 */
fun Pedido.aplicarAccesoEntrega(rol: RolUsuario, usuarioId: String?, privado: DatosEntrega?): Pedido = when {
    !AccesoDatosEntrega.puedeLeer(rol, this, usuarioId) -> sinDatosEntrega()
    privado != null -> conDatosEntrega(privado)
    else -> this
}
