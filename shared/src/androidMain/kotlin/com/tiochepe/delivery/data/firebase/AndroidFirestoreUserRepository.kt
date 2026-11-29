package com.tiochepe.delivery.data.firebase

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.Usuario
import com.tiochepe.delivery.domain.model.rolUsuarioFromVisual
import com.tiochepe.delivery.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class AndroidFirestoreUserRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : UserRepository {
    override suspend fun getUser(userId: String): AppResult<Usuario> = try {
        val snapshot = firestore.collection(USERS_COLLECTION).document(userId).get().awaitTask()
        if (!snapshot.exists()) return AppResult.Failure(AppError.MissingProfile)

        val estado = snapshot.getString(FIELD_ESTADO)
        if (estado != ESTADO_ACTIVO) return AppResult.Failure(AppError.InactiveUser)

        val rol = rolUsuarioFromVisual(snapshot.getString(FIELD_ROL_VISUAL))
            ?: return AppResult.Failure(AppError.InvalidRole)
        val nombre = snapshot.getString(FIELD_NOMBRE)?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.MissingProfile)
        val correo = snapshot.getString(FIELD_CORREO)?.takeIf { it.isNotBlank() }
            ?: return AppResult.Failure(AppError.MissingProfile)

        AppResult.Success(
            Usuario(
                id = userId,
                nombre = nombre,
                correo = correo,
                telefono = snapshot.getString(FIELD_TELEFONO),
                rol = rol,
                activo = true
            )
        )
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override fun observeUsersByRole(role: RolUsuario): Flow<AppResult<List<Usuario>>> {
        return flowOf(AppResult.Failure(AppError.PermissionDenied))
    }

    override suspend fun createClientProfile(user: Usuario): AppResult<Unit> = try {
        val profile = mapOf(
            FIELD_NOMBRE to user.nombre.trim(),
            FIELD_CORREO to user.correo.trim().lowercase(),
            FIELD_TELEFONO to user.telefono.orEmpty().trim(),
            FIELD_ROL_VISUAL to ROL_CLIENTE,
            FIELD_ESTADO to ESTADO_ACTIVO,
            FIELD_FECHA_REGISTRO to FieldValue.serverTimestamp()
        )
        firestore.collection(USERS_COLLECTION).document(user.id).set(profile).awaitTask()
        AppResult.Success(Unit)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    // M7: las reglas solo permiten cambiar nombre, correo y telefono del propio documento.
    override suspend fun actualizarPerfil(userId: String, nombre: String, telefono: String): AppResult<Unit> = try {
        firestore.collection(USERS_COLLECTION).document(userId)
            .update(mapOf(FIELD_NOMBRE to nombre.trim(), FIELD_TELEFONO to telefono.trim()))
            .awaitTask()
        AppResult.Success(Unit)
    } catch (throwable: Throwable) {
        AppResult.Failure(AndroidFirebaseErrorMapper.map(throwable))
    }

    override suspend fun updateUserStatus(userId: String, active: Boolean): AppResult<Unit> {
        return AppResult.Failure(AppError.PermissionDenied)
    }

    private companion object {
        const val USERS_COLLECTION = "usuarios"
        const val FIELD_NOMBRE = "nombre"
        const val FIELD_CORREO = "correo"
        const val FIELD_TELEFONO = "telefono"
        const val FIELD_ESTADO = "estado"
        const val FIELD_ROL_VISUAL = "rolVisual"
        const val FIELD_FECHA_REGISTRO = "fechaRegistro"
        const val ROL_CLIENTE = "cliente"
        const val ESTADO_ACTIVO = "activo"
    }
}
