package com.tiochepe.delivery.data.firebase

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.repository.DireccionRepository

/** M7: usuarios/{uid}/direcciones/{id}. firestore.rules solo permite al dueno. */
class AndroidFirestoreDireccionRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : DireccionRepository {
    private fun direcciones(usuarioId: String) =
        firestore.collection(USERS_COLLECTION).document(usuarioId).collection(DIRECCIONES_COLLECTION)

    override suspend fun listarDirecciones(usuarioId: String): AppResult<List<Direccion>> = try {
        val snapshot = direcciones(usuarioId).limit(LIMITE_LECTURA).get().awaitTask()
        AppResult.Success(
            snapshot.documents.mapNotNull { document ->
                val alias = document.getString(FIELD_ALIAS)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val direccion = document.getString(FIELD_DIRECCION)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Direccion(
                    id = document.id,
                    alias = alias,
                    direccion = direccion,
                    referencia = document.getString(FIELD_REFERENCIA).orEmpty()
                )
            }
        )
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun guardarDireccion(usuarioId: String, direccion: Direccion): AppResult<Direccion> = try {
        val datos = mapOf(
            FIELD_ALIAS to direccion.alias.trim(),
            FIELD_DIRECCION to direccion.direccion.trim(),
            FIELD_REFERENCIA to direccion.referencia.trim(),
            FIELD_FECHA_ACTUALIZACION to FieldValue.serverTimestamp()
        )
        val guardada = if (direccion.id.isBlank()) {
            val referencia = direcciones(usuarioId).document()
            referencia.set(datos + (FIELD_FECHA_CREACION to FieldValue.serverTimestamp())).awaitTask()
            direccion.copy(id = referencia.id)
        } else {
            direcciones(usuarioId).document(direccion.id).update(datos).awaitTask()
            direccion
        }
        AppResult.Success(guardada)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun eliminarDireccion(usuarioId: String, direccionId: String): AppResult<Unit> = try {
        direcciones(usuarioId).document(direccionId).delete().awaitTask()
        AppResult.Success(Unit)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    private companion object {
        const val USERS_COLLECTION = "usuarios"
        const val DIRECCIONES_COLLECTION = "direcciones"
        const val FIELD_ALIAS = "alias"
        const val FIELD_DIRECCION = "direccion"
        const val FIELD_REFERENCIA = "referencia"
        const val FIELD_FECHA_CREACION = "fechaCreacion"
        const val FIELD_FECHA_ACTUALIZACION = "fechaActualizacion"
        const val LIMITE_LECTURA = 20L
    }
}
