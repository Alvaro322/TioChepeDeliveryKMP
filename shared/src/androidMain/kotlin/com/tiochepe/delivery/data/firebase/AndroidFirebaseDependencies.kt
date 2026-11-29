package com.tiochepe.delivery.data.firebase

import com.tiochepe.delivery.di.AppDependencies

object AndroidFirebaseDependencies {
    fun create(): AppDependencies = AppDependencies(
        authRepository = AndroidFirebaseAuthRepository(),
        userRepository = AndroidFirestoreUserRepository(),
        productRepository = AndroidFirestoreProductRepository(),
        orderRepository = AndroidFirestoreOrderRepository(),
        direccionRepository = AndroidFirestoreDireccionRepository()
    )
}
