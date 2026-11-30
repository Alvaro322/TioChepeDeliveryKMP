package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.CancellationException

/**
 * M11B: antes de cerrar la sesion finaliza el seguimiento que el repartidor estaba compartiendo
 * (despues de signOut ya no tendria permiso para escribirlo). Un fallo ahi no impide cerrar sesion.
 */
class CerrarSesionUseCase(
    private val authRepository: AuthRepository,
    private val finalizarSeguimiento: FinalizarSeguimientoUseCase? = null
) {
    suspend operator fun invoke(): AppResult<Unit> {
        try {
            finalizarSeguimiento?.todos()
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Throwable) {
            // Se cierra la sesion igual; para el cliente la ubicacion vence a los 2 minutos.
        }
        return authRepository.signOut()
    }
}
