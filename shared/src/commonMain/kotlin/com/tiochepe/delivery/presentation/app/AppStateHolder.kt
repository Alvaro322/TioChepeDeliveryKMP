package com.tiochepe.delivery.presentation.app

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

class AppStateHolder(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
) {
    private val _state = MutableStateFlow(AppScreenState())
    val state: StateFlow<AppScreenState> = _state.asStateFlow()

    private val _effects = MutableSharedFlow<AppScreenEffect>()
    val effects: SharedFlow<AppScreenEffect> = _effects.asSharedFlow()

    fun onEvent(event: AppScreenEvent) {
        when (event) {
            is AppScreenEvent.SelectModule -> navigate(event.module)
            AppScreenEvent.BackToSelector -> navigate(DemoModule.SELECTOR)
        }
    }

    private fun navigate(module: DemoModule) {
        _state.update { it.copy(selectedModule = module) }
        scope.launch { _effects.emit(AppScreenEffect.NavigateToModule(module)) }
    }
}