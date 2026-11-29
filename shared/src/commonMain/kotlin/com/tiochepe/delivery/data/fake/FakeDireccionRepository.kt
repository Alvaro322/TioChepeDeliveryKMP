package com.tiochepe.delivery.data.fake

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.repository.DireccionRepository
import kotlinx.coroutines.delay

/** M7: direcciones en memoria separadas por uid, igual que usuarios/{uid}/direcciones. */
class FakeDireccionRepository(
    initial: Map<String, List<Direccion>> = FakeData.direcciones,
    private val operationDelayMillis: Long = 150L,
    private var failure: AppError? = null
) : DireccionRepository {
    private val porUsuario: MutableMap<String, MutableList<Direccion>> =
        initial.mapValues { (_, lista) -> lista.toMutableList() }.toMutableMap()
    private var contador = 1

    override suspend fun listarDirecciones(usuarioId: String): AppResult<List<Direccion>> {
        delay(operationDelayMillis)
        failure?.let { return AppResult.Failure(it) }
        return AppResult.Success(porUsuario[usuarioId].orEmpty().toList())
    }

    override suspend fun guardarDireccion(usuarioId: String, direccion: Direccion): AppResult<Direccion> {
        delay(operationDelayMillis)
        failure?.let { return AppResult.Failure(it) }
        val lista = porUsuario.getOrPut(usuarioId) { mutableListOf() }
        if (direccion.id.isBlank()) {
            val nueva = direccion.copy(id = "direccion-${contador++}")
            lista += nueva
            return AppResult.Success(nueva)
        }
        val indice = lista.indexOfFirst { it.id == direccion.id }
        if (indice < 0) return AppResult.Failure(AppError.NotFound("direccion"))
        lista[indice] = direccion
        return AppResult.Success(direccion)
    }

    override suspend fun eliminarDireccion(usuarioId: String, direccionId: String): AppResult<Unit> {
        delay(operationDelayMillis)
        failure?.let { return AppResult.Failure(it) }
        val eliminada = porUsuario[usuarioId]?.removeAll { it.id == direccionId } == true
        return if (eliminada) AppResult.Success(Unit) else AppResult.Failure(AppError.NotFound("direccion"))
    }

    fun setFailure(error: AppError?) {
        failure = error
    }

    fun direccionesDe(usuarioId: String): List<Direccion> = porUsuario[usuarioId].orEmpty().toList()
}
