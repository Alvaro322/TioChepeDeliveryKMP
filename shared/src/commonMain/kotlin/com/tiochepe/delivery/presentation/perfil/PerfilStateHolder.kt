package com.tiochepe.delivery.presentation.perfil

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.usecase.ActualizarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarDireccionesUseCase
import com.tiochepe.delivery.domain.usecase.EliminarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.GuardarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.ValidarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.ValidarPerfilUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.toListUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PerfilStateHolder(
    private val actualizarPerfil: ActualizarPerfilUseCase,
    private val consultarDirecciones: ConsultarDireccionesUseCase,
    private val guardarDireccion: GuardarDireccionUseCase,
    private val eliminarDireccion: EliminarDireccionUseCase,
    private val validarPerfil: ValidarPerfilUseCase = ValidarPerfilUseCase(),
    private val validarDireccion: ValidarDireccionUseCase = ValidarDireccionUseCase(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) {
    private val _state = MutableStateFlow(PerfilState())
    val state: StateFlow<PerfilState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<PerfilEffect>()
    val effects: SharedFlow<PerfilEffect> = _effects.asSharedFlow()

    private var direcciones: List<Direccion> = emptyList()

    fun clearPrivateState() {
        direcciones = emptyList()
        _state.value = PerfilState()
    }

    fun onEvent(event: PerfilEvent) {
        when (event) {
            is PerfilEvent.Cargar -> cargar(event)
            is PerfilEvent.NombreChanged -> updateIfIdle { copy(nombre = event.value, nombreError = null) }
            is PerfilEvent.TelefonoChanged -> updateIfIdle { copy(telefono = event.value.soloCelular(), telefonoError = null) }
            PerfilEvent.GuardarPerfil -> guardarPerfil()
            PerfilEvent.ReintentarDirecciones -> cargarDirecciones()
            is PerfilEvent.AliasChanged -> updateIfIdle { copy(alias = event.value.take(ValidarDireccionUseCase.ALIAS_MAXIMO), aliasError = null) }
            is PerfilEvent.DireccionChanged -> updateIfIdle { copy(direccion = event.value.take(ValidarDireccionUseCase.TEXTO_MAXIMO), direccionError = null) }
            is PerfilEvent.ReferenciaChanged -> updateIfIdle { copy(referencia = event.value.take(ValidarDireccionUseCase.TEXTO_MAXIMO), referenciaError = null) }
            is PerfilEvent.EditarDireccion -> editar(event.direccionId)
            PerfilEvent.CancelarEdicion -> updateIfIdle { limpiarFormulario() }
            PerfilEvent.GuardarDireccion -> guardarDireccionActual()
            is PerfilEvent.EliminarDireccion -> eliminar(event.direccionId)
        }
    }

    private fun updateIfIdle(reducer: PerfilState.() -> PerfilState) {
        if (_state.value.isBusy) return
        _state.update { it.reducer() }
    }

    private fun cargar(event: PerfilEvent.Cargar) {
        if (_state.value.isBusy) return
        _state.update {
            it.copy(
                correo = event.correo,
                nombre = event.nombre,
                telefono = event.telefono.orEmpty(),
                nombreError = null,
                telefonoError = null
            ).limpiarFormulario()
        }
        cargarDirecciones()
    }

    private fun cargarDirecciones() {
        scope.launch {
            _state.update { it.copy(direccionesState = UiState.Loading) }
            when (val result = safe { consultarDirecciones() }) {
                is AppResult.Success -> {
                    direcciones = result.data
                    _state.update { it.copy(direccionesState = result.data.toListUiState()) }
                }
                is AppResult.Failure -> _state.update {
                    it.copy(direccionesState = UiState.Error(result.error, result.error.canRetryRead()))
                }
            }
        }
    }

    private fun guardarPerfil() {
        val current = _state.value
        if (current.isBusy) return
        val errores = validarPerfil(current.nombre, current.telefono)
        if (!errores.esValido) {
            _state.update { it.copy(nombreError = errores.nombre, telefonoError = errores.telefono) }
            return
        }
        scope.launch {
            _state.update { it.copy(guardandoPerfil = true) }
            when (val result = safe { actualizarPerfil(current.nombre, current.telefono) }) {
                is AppResult.Success -> {
                    _state.update { it.copy(guardandoPerfil = false, nombre = result.data.nombre, telefono = result.data.telefono) }
                    _effects.emit(PerfilEffect.PerfilActualizado(result.data.nombre, result.data.telefono))
                    _effects.emit(PerfilEffect.ShowMessage("Perfil actualizado."))
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(guardandoPerfil = false) }
                    _effects.emit(PerfilEffect.ShowMessage(result.error.toUserMessage()))
                }
            }
        }
    }

    private fun editar(direccionId: String) {
        val elegida = direcciones.firstOrNull { it.id == direccionId } ?: return
        updateIfIdle {
            copy(
                editandoDireccionId = elegida.id,
                alias = elegida.alias,
                direccion = elegida.direccion,
                referencia = elegida.referencia,
                aliasError = null,
                direccionError = null,
                referenciaError = null
            )
        }
    }

    private fun guardarDireccionActual() {
        val current = _state.value
        if (current.isBusy) return
        val borrador = Direccion(
            id = current.editandoDireccionId.orEmpty(),
            alias = current.alias,
            direccion = current.direccion,
            referencia = current.referencia
        )
        val errores = validarDireccion(borrador)
        if (!errores.esValido) {
            _state.update {
                it.copy(aliasError = errores.alias, direccionError = errores.direccion, referenciaError = errores.referencia)
            }
            return
        }
        scope.launch {
            _state.update { it.copy(guardandoDireccion = true) }
            when (val result = safe { guardarDireccion(borrador, direcciones) }) {
                is AppResult.Success -> {
                    val guardada = result.data
                    direcciones = (direcciones.filterNot { it.id == guardada.id } + guardada).sortedBy { it.alias.lowercase() }
                    _state.update {
                        it.copy(guardandoDireccion = false, direccionesState = direcciones.toListUiState()).limpiarFormulario()
                    }
                    _effects.emit(PerfilEffect.DireccionesCambiadas)
                    _effects.emit(PerfilEffect.ShowMessage("Dirección guardada."))
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(guardandoDireccion = false) }
                    _effects.emit(PerfilEffect.ShowMessage(result.error.toUserMessage()))
                }
            }
        }
    }

    private fun eliminar(direccionId: String) {
        if (_state.value.isBusy) return
        scope.launch {
            _state.update { it.copy(guardandoDireccion = true) }
            when (val result = safe { eliminarDireccion(direccionId) }) {
                is AppResult.Success -> {
                    direcciones = direcciones.filterNot { it.id == direccionId }
                    _state.update {
                        val base = it.copy(guardandoDireccion = false, direccionesState = direcciones.toListUiState())
                        if (it.editandoDireccionId == direccionId) base.limpiarFormulario() else base
                    }
                    _effects.emit(PerfilEffect.DireccionesCambiadas)
                    _effects.emit(PerfilEffect.ShowMessage("Dirección eliminada."))
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(guardandoDireccion = false) }
                    _effects.emit(PerfilEffect.ShowMessage(result.error.toUserMessage()))
                }
            }
        }
    }

    private fun PerfilState.limpiarFormulario(): PerfilState = copy(
        editandoDireccionId = null,
        alias = "",
        direccion = "",
        referencia = "",
        aliasError = null,
        direccionError = null,
        referenciaError = null
    )

    private suspend fun <T> safe(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }
}
