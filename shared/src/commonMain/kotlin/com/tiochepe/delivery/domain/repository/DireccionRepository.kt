package com.tiochepe.delivery.domain.repository

import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Direccion

/** M7: direcciones guardadas en usuarios/{uid}/direcciones. Solo el dueno las lee y escribe. */
interface DireccionRepository {
    suspend fun listarDirecciones(usuarioId: String): AppResult<List<Direccion>>

    /** Si [direccion].id esta vacio crea una nueva; si no, la reemplaza. Devuelve la direccion con id. */
    suspend fun guardarDireccion(usuarioId: String, direccion: Direccion): AppResult<Direccion>

    suspend fun eliminarDireccion(usuarioId: String, direccionId: String): AppResult<Unit>
}
