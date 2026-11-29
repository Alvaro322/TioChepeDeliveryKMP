package com.tiochepe.delivery.presentation.perfil

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.usecase.CompletarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.ValidarPerfilUseCase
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

class CompletarPerfilStateHolder(
    private val completarPerfil: CompletarPerfilUseCase,
    private val validarPerfil: ValidarPerfilUseCase = ValidarPerfilUseCase(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) {
    private val _state = MutableStateFlow(CompletarPerfilState())
    val state: StateFlow<CompletarPerfilState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<CompletarPerfilEffect>()
    val effects: SharedFlow<CompletarPerfilEffect> = _effects.asSharedFlow()

    fun onEvent(event: CompletarPerfilEvent) {
        when (event) {
            CompletarPerfilEvent.Iniciar -> _state.value = CompletarPerfilState(correo = completarPerfil.correoCuenta().orEmpty())
            is CompletarPerfilEvent.NombreChanged -> updateIfIdle {
                copy(nombre = event.value, nombreError = null, errorMessage = null)
            }
            is CompletarPerfilEvent.TelefonoChanged -> updateIfIdle {
                copy(telefono = event.value.soloCelular(), telefonoError = null, errorMessage = null)
            }
            CompletarPerfilEvent.Guardar -> guardar()
        }
    }

    private fun updateIfIdle(reducer: CompletarPerfilState.() -> CompletarPerfilState) {
        if (_state.value.isBusy) return
        _state.update { it.reducer() }
    }

    private fun guardar() {
        val current = _state.value
        if (current.isBusy) return
        val errores = validarPerfil(current.nombre, current.telefono)
        if (!errores.esValido) {
            _state.update { it.copy(nombreError = errores.nombre, telefonoError = errores.telefono) }
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true, errorMessage = null) }
            val result = try {
                completarPerfil(current.nombre, current.telefono)
            } catch (_: Throwable) {
                AppResult.Failure(AppError.ServerError)
            }
            when (result) {
                is AppResult.Success -> {
                    _state.update { it.copy(isBusy = false) }
                    _effects.emit(CompletarPerfilEffect.ShowMessage("Perfil completado."))
                    _effects.emit(CompletarPerfilEffect.Completado(result.data))
                }
                is AppResult.Failure -> {
                    val message = result.error.toUserMessage()
                    _state.update { it.copy(isBusy = false, errorMessage = message) }
                    _effects.emit(CompletarPerfilEffect.ShowMessage(message))
                }
            }
        }
    }
}
