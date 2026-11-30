package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.repository.AuthRepository

/**
 * Cierre final: uid de la sesion actual (Firebase Auth en Android, FakeAuthRepository en iOS/pruebas).
 * Reemplaza el clienteId fijo "cliente-demo" que usaba ClienteStateHolder. null = sin sesion.
 */
class ObtenerUsuarioActualIdUseCase(private val authRepository: AuthRepository) {
    operator fun invoke(): String? = authRepository.currentUserId.value?.takeIf { it.isNotBlank() }
}
