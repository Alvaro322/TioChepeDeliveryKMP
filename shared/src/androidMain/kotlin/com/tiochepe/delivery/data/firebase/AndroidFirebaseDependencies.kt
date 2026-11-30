package com.tiochepe.delivery.data.firebase

import com.tiochepe.delivery.di.AppDependencies

object AndroidFirebaseDependencies {
    /**
     * M11B: una sola instancia para la app y SeguimientoUbicacionService, asi el cierre de sesion
     * sabe que pedidos estaba compartiendo el servicio.
     */
    val seguimientoRepository: AndroidFirestoreSeguimientoRepository by lazy { AndroidFirestoreSeguimientoRepository() }

    fun create(): AppDependencies = AppDependencies(
        authRepository = AndroidFirebaseAuthRepository(),
        userRepository = AndroidFirestoreUserRepository(),
        productRepository = AndroidFirestoreProductRepository(),
        orderRepository = AndroidFirestoreOrderRepository(),
        direccionRepository = AndroidFirestoreDireccionRepository(),
        seguimientoRepository = seguimientoRepository
    )
}
