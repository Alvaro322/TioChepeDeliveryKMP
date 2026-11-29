package com.tiochepe.delivery.di

import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeDireccionRepository
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.data.fake.FakeUserRepository
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.DireccionRepository
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.repository.ProductRepository
import com.tiochepe.delivery.domain.repository.UserRepository

data class AppDependencies(
    val authRepository: AuthRepository,
    val userRepository: UserRepository,
    val productRepository: ProductRepository,
    val orderRepository: OrderRepository,
    val direccionRepository: DireccionRepository = FakeDireccionRepository()
) {
    companion object {
        fun fake(): AppDependencies = AppDependencies(
            authRepository = FakeAuthRepository(initialUserId = null),
            userRepository = FakeUserRepository(),
            productRepository = FakeProductRepository(),
            orderRepository = FakeOrderRepository(),
            direccionRepository = FakeDireccionRepository()
        )
    }
}
