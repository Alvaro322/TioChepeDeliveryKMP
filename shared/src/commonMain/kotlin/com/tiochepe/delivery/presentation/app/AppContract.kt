package com.tiochepe.delivery.presentation.app

data class AppScreenState(
    val selectedModule: DemoModule = DemoModule.SELECTOR
)

sealed interface AppScreenEvent {
    data class SelectModule(val module: DemoModule) : AppScreenEvent
    data object BackToSelector : AppScreenEvent
}

sealed interface AppScreenEffect {
    data class NavigateToModule(val module: DemoModule) : AppScreenEffect
}