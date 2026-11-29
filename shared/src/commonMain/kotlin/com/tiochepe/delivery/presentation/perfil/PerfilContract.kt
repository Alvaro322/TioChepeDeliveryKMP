package com.tiochepe.delivery.presentation.perfil

import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.presentation.UiState

/** M7: "Mi perfil" del cliente (datos personales y direcciones guardadas). */
data class PerfilState(
    val correo: String = "",
    val nombre: String = "",
    val telefono: String = "",
    val nombreError: String? = null,
    val telefonoError: String? = null,
    val guardandoPerfil: Boolean = false,
    val direccionesState: UiState<List<Direccion>> = UiState.Idle,
    val editandoDireccionId: String? = null,
    val alias: String = "",
    val direccion: String = "",
    val referencia: String = "",
    val aliasError: String? = null,
    val direccionError: String? = null,
    val referenciaError: String? = null,
    val guardandoDireccion: Boolean = false
) {
    val isBusy: Boolean get() = guardandoPerfil || guardandoDireccion
}

sealed interface PerfilEvent {
    data class Cargar(val nombre: String, val correo: String, val telefono: String?) : PerfilEvent
    data class NombreChanged(val value: String) : PerfilEvent
    data class TelefonoChanged(val value: String) : PerfilEvent
    data object GuardarPerfil : PerfilEvent
    data object ReintentarDirecciones : PerfilEvent
    data class AliasChanged(val value: String) : PerfilEvent
    data class DireccionChanged(val value: String) : PerfilEvent
    data class ReferenciaChanged(val value: String) : PerfilEvent
    data class EditarDireccion(val direccionId: String) : PerfilEvent
    data object CancelarEdicion : PerfilEvent
    data object GuardarDireccion : PerfilEvent
    data class EliminarDireccion(val direccionId: String) : PerfilEvent
}

sealed interface PerfilEffect {
    data class ShowMessage(val message: String) : PerfilEffect
    data class PerfilActualizado(val nombre: String, val telefono: String) : PerfilEffect
    /** Avisa al carrito para que recargue las direcciones guardadas. */
    data object DireccionesCambiadas : PerfilEffect
}

/** M7: pantalla "Completa tu perfil" cuando falta usuarios/{uid}. */
data class CompletarPerfilState(
    val correo: String = "",
    val nombre: String = "",
    val telefono: String = "",
    val nombreError: String? = null,
    val telefonoError: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false
)

sealed interface CompletarPerfilEvent {
    data object Iniciar : CompletarPerfilEvent
    data class NombreChanged(val value: String) : CompletarPerfilEvent
    data class TelefonoChanged(val value: String) : CompletarPerfilEvent
    data object Guardar : CompletarPerfilEvent
}

sealed interface CompletarPerfilEffect {
    data class ShowMessage(val message: String) : CompletarPerfilEffect
    data class Completado(val session: AuthSession) : CompletarPerfilEffect
}

/** Solo digitos y como maximo 9 (celular peruano). */
internal fun String.soloCelular(): String = filter { it.isDigit() }.take(9)
