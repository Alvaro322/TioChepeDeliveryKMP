package com.tiochepe.delivery.presentation.admin

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.common.canRetryRead
import com.tiochepe.delivery.presentation.common.toUi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdministradorStateHolder(
    private val consultarResumen: ConsultarResumenAdministradorUseCase,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
    private val loadDelayMillis: Long = 350L
) {
    private val _state = MutableStateFlow(AdministradorScreenState())
    val state: StateFlow<AdministradorScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<AdministradorScreenEffect>()
    val effects: SharedFlow<AdministradorScreenEffect> = _effects.asSharedFlow()

    fun clearPrivateState() {
        _state.value = AdministradorScreenState()
    }

    fun onEvent(event: AdministradorScreenEvent) {
        when (event) {
            AdministradorScreenEvent.Load,
            AdministradorScreenEvent.Retry -> load()
        }
    }

    fun load() {
        scope.launch {
            _state.update { it.copy(summaryState = UiState.Loading, isBusy = true) }
            delay(loadDelayMillis)
            when (val result = safeResult { consultarResumen() }) {
                is AppResult.Failure -> {
                    _state.update { it.copy(summaryState = UiState.Error(result.error, result.error.canRetryRead()), isBusy = false) }
                    showMessage(result.error.toUserMessage())
                }
                is AppResult.Success -> _state.update {
                    it.copy(
                        summaryState = if (result.data.totalPedidos == 0) UiState.Empty else UiState.Success(result.data.toUi()),
                        isBusy = false
                    )
                }
            }
        }
    }

    private suspend fun showMessage(message: String) {
        _effects.emit(AdministradorScreenEffect.ShowMessage(message))
    }

    private suspend fun <T> safeResult(block: suspend () -> AppResult<T>): AppResult<T> = try {
        block()
    } catch (_: Throwable) {
        AppResult.Failure(AppError.ServerError)
    }
}
