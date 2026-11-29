package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.repository.AuthRepository
import com.tiochepe.delivery.domain.repository.DireccionRepository

/** M7: direcciones del usuario de la sesion actual (nunca de otro uid). */
class ConsultarDireccionesUseCase(
    private val authRepository: AuthRepository,
    private val direccionRepository: DireccionRepository
) {
    suspend operator fun invoke(): AppResult<List<Direccion>> {
        val userId = authRepository.currentUserId.value ?: return AppResult.Failure(AppError.SessionExpired)
        return when (val result = direccionRepository.listarDirecciones(userId)) {
            is AppResult.Failure -> result
            is AppResult.Success -> AppResult.Success(result.data.sortedBy { it.alias.lowercase() })
        }
    }
}

class GuardarDireccionUseCase(
    private val authRepository: AuthRepository,
    private val direccionRepository: DireccionRepository,
    private val validarDireccion: ValidarDireccionUseCase = ValidarDireccionUseCase()
) {
    /** [existentes] permite rechazar alias repetidos y el maximo sin otra lectura. */
    suspend operator fun invoke(direccion: Direccion, existentes: List<Direccion> = emptyList()): AppResult<Direccion> {
        val userId = authRepository.currentUserId.value ?: return AppResult.Failure(AppError.SessionExpired)
        val limpia = direccion.copy(
            alias = direccion.alias.trim(),
            direccion = direccion.direccion.trim(),
            referencia = direccion.referencia.trim()
        )
        validarDireccion(limpia).primerMensaje()?.let { return AppResult.Failure(AppError.Validation(it)) }
        val otras = existentes.filter { it.id != limpia.id }
        if (otras.any { it.alias.equals(limpia.alias, ignoreCase = true) }) {
            return AppResult.Failure(AppError.Validation(MENSAJE_ALIAS_REPETIDO))
        }
        if (limpia.id.isBlank() && otras.size >= ValidarDireccionUseCase.MAXIMO_DIRECCIONES) {
            return AppResult.Failure(AppError.Validation(ValidarDireccionUseCase.MENSAJE_MAXIMO))
        }
        return direccionRepository.guardarDireccion(userId, limpia)
    }

    companion object {
        const val MENSAJE_ALIAS_REPETIDO = "Ya tienes una dirección con ese alias."
    }
}

class EliminarDireccionUseCase(
    private val authRepository: AuthRepository,
    private val direccionRepository: DireccionRepository
) {
    suspend operator fun invoke(direccionId: String): AppResult<Unit> {
        val userId = authRepository.currentUserId.value ?: return AppResult.Failure(AppError.SessionExpired)
        if (direccionId.isBlank()) return AppResult.Failure(AppError.NotFound("direccion"))
        return direccionRepository.eliminarDireccion(userId, direccionId)
    }
}
