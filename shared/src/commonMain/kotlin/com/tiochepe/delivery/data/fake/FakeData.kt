package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.domain.model.Producto
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario

object FakeData {
    const val APPETIZE_DEMO_PASSWORD = "TioChepe#2026"

    val productos = listOf(
        Producto("pollo-cuarto", "1/4 Pollo a la Brasa", "Con papas fritas, ensalada y cremas", 1500L, "Pollos", true),
        Producto("pollo-medio", "1/2 Pollo a la Brasa", "Con papas fritas, ensalada y cremas", 2800L, "Pollos", true),
        Producto("pollo-entero", "Pollo entero familiar", "Pollo entero con papas, ensalada y cremas", 5500L, "Combos", true),
        Producto("salchipollo", "Salchipollo", "Salchipapa con presa de pollo", 1200L, "Combos", true),
        Producto("parrilla-personal", "Parrilla personal", "Carne, pollo, papas y ensalada", 2200L, "Parrillas", true),
        Producto("gaseosa-15", "Gaseosa 1.5 L", "Bebida familiar", 800L, "Bebidas", true)
    )

    val usuarios = listOf(
        Usuario("cliente-demo", "Cliente Appetize", "cliente.test@tiochepe.com", "999888777", RolUsuario.CLIENTE, true),
        Usuario("recepcion-demo", "Recepcion Appetize", "recepcion.test@tiochepe.com", null, RolUsuario.RECEPCION, true),
        Usuario("cocina-demo", "Cocina Appetize", "cocina.test@tiochepe.com", null, RolUsuario.COCINA, true),
        Usuario("repartidor-demo", "Repartidor Appetize", "repartidor.test@tiochepe.com", "988777666", RolUsuario.REPARTIDOR, true),
        Usuario("admin-demo", "Administrador Appetize", "admin.test@tiochepe.com", null, RolUsuario.ADMIN, true)
    )

    val credencialesDemo = mapOf(
        ("cliente.test@tiochepe.com" to APPETIZE_DEMO_PASSWORD) to "cliente-demo",
        ("recepcion.test@tiochepe.com" to APPETIZE_DEMO_PASSWORD) to "recepcion-demo",
        ("cocina.test@tiochepe.com" to APPETIZE_DEMO_PASSWORD) to "cocina-demo",
        ("repartidor.test@tiochepe.com" to APPETIZE_DEMO_PASSWORD) to "repartidor-demo",
        ("admin.test@tiochepe.com" to APPETIZE_DEMO_PASSWORD) to "admin-demo",
        ("cliente@demo.local" to "123456") to "cliente-demo",
        ("admin@demo.local" to "123456") to "admin-demo"
    )
}
