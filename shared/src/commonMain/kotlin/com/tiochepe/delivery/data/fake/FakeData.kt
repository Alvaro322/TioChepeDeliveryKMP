package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario

object FakeData {
    val productos = listOf(
        Producto("pollo-cuarto", "1/4 Pollo a la Brasa", "Con papas fritas, ensalada y cremas", 1500L, "Pollos", true),
        Producto("pollo-medio", "1/2 Pollo a la Brasa", "Con papas fritas, ensalada y cremas", 2800L, "Pollos", true),
        Producto("pollo-entero", "Pollo entero familiar", "Pollo entero con papas, ensalada y cremas", 5500L, "Combos", true),
        Producto("salchipollo", "Salchipollo", "Salchipapa con presa de pollo", 1200L, "Combos", true),
        Producto("parrilla-personal", "Parrilla personal", "Carne, pollo, papas y ensalada", 2200L, "Parrillas", true),
        Producto("gaseosa-15", "Gaseosa 1.5 L", "Bebida familiar", 800L, "Bebidas", true)
    )

    val usuarios = listOf(
        Usuario("cliente-demo", "Cliente Demo", "cliente@demo.local", "999888777", RolUsuario.CLIENTE, true),
        Usuario("recepcion-demo", "Recepción Demo", "recepcion@demo.local", null, RolUsuario.RECEPCION, true),
        Usuario("cocina-demo", "Cocina Demo", "cocina@demo.local", null, RolUsuario.COCINA, true),
        Usuario("repartidor-demo", "Repartidor Demo", "repartidor@demo.local", "988777666", RolUsuario.REPARTIDOR, true),
        Usuario("admin-demo", "Administrador Demo", "admin@demo.local", null, RolUsuario.ADMIN, true)
    )

    /** M7: direcciones guardadas por uid (usuarios/{uid}/direcciones). */
    val direcciones: Map<String, List<Direccion>> = mapOf(
        "cliente-demo" to listOf(
            Direccion("casa-demo", "Casa", "Jr. Bolognesi 123, Pampas, Tayacaja", "Frente al parque"),
            Direccion("trabajo-demo", "Trabajo", "Av. Tayacaja 456, Pampas, Tayacaja", "Tercer piso")
        )
    )
}