package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.UbicacionEntrega

/**
 * M11A: misma validacion que firestore.rules para privado/entrega:
 * lat entre -90 y 90, lng entre -180 y 180 (NaN e infinito no son validos).
 */
class ValidarUbicacionUseCase {
    operator fun invoke(ubicacion: UbicacionEntrega): AppResult<UbicacionEntrega> = when {
        !esLatitudValida(ubicacion.lat) ->
            AppResult.Failure(AppError.Validation("La latitud debe estar entre -90 y 90."))
        !esLongitudValida(ubicacion.lng) ->
            AppResult.Failure(AppError.Validation("La longitud debe estar entre -180 y 180."))
        else -> AppResult.Success(ubicacion)
    }

    fun esValida(ubicacion: UbicacionEntrega): Boolean =
        esLatitudValida(ubicacion.lat) && esLongitudValida(ubicacion.lng)

    private fun esLatitudValida(lat: Double): Boolean = lat.isFinite() && lat >= -90.0 && lat <= 90.0

    private fun esLongitudValida(lng: Double): Boolean = lng.isFinite() && lng >= -180.0 && lng <= 180.0
}
