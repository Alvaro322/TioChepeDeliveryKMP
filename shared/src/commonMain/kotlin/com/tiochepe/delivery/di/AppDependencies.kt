package com.tiochepe.delivery.di

import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeDireccionRepository
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.data.fake.FakeSeguimientoRepository
import com.tiochepe.delivery.data.fake.FakeUserRepository
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.DireccionRepository
import com.tiochepe.delivery.domain.repository.OrderRepository
import com.tiochepe.delivery.domain.repository.ProductRepository
import com.tiochepe.delivery.domain.repository.SeguimientoRepository
import com.tiochepe.delivery.domain.repository.UserRepository

data class AppDependencies(
    val authRepository: AuthRepository,
    val userRepository: UserRepository,
    val productRepository: ProductRepository,
    val orderRepository: OrderRepository,
    val direccionRepository: DireccionRepository = FakeDireccionRepository(),
    /** M11B: seguimiento en vivo del repartidor (seguimiento/{pedidoId}). */
    val seguimientoRepository: SeguimientoRepository = FakeSeguimientoRepository()
) {
    companion object {
        fun fake(): AppDependencies {
            val authRepository = FakeAuthRepository(initialUserId = null)
            return AppDependencies(
                authRepository = authRepository,
                userRepository = FakeUserRepository(),
                productRepository = FakeProductRepository(),
                // Cierre final: "Mis pedidos" y los pedidos nuevos usan el uid de la sesion fake.
                orderRepository = FakeOrderRepository(clienteActualId = { authRepository.currentUserId.value }),
                direccionRepository = FakeDireccionRepository(),
                seguimientoRepository = FakeSeguimientoRepository()
            )
        }
    }
}
