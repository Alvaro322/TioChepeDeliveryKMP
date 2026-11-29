package com.tiochepe.delivery

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.tiochepe.delivery.di.AppDependencies
import com.tiochepe.delivery.presentation.common.rememberCompartidorArchivos
import com.tiochepe.delivery.presentation.theme.TioChepeTheme

/**
 * Punto de entrada de la UI. M9: el ensamblaje vive en AppDependenciasUi.kt,
 * los efectos en AppEfectos.kt y la navegacion en AppNavegacion.kt.
 */
@Composable
fun App(dependencies: AppDependencies? = null) {
    val scope = rememberCoroutineScope()
    val appDependencies = remember { dependencies ?: AppDependencies.fake() }
    val holders = rememberAppStateHolders(appDependencies, scope)
    val compartidorArchivos = rememberCompartidorArchivos()

    val loginState by holders.login.state.collectAsState()
    val appState by holders.app.state.collectAsState()
    val message = remember { mutableStateOf<String?>(null) }
    val showRegister = remember { mutableStateOf(false) }

    AppEfectos(
        holders = holders,
        loginState = loginState,
        appState = appState,
        compartidorArchivos = compartidorArchivos,
        message = message,
        showRegister = showRegister
    )

    TioChepeTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            AppNavegacion(
                holders = holders,
                loginState = loginState,
                appState = appState,
                message = message,
                showRegister = showRegister
            )
        }
    }
}
