package com.tiochepe.delivery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.presentation.admin.AdministradorScreen
import com.tiochepe.delivery.presentation.app.AppScreenState
import com.tiochepe.delivery.presentation.app.DemoModule
import com.tiochepe.delivery.presentation.client.ClienteScreen
import com.tiochepe.delivery.presentation.cocina.CocinaScreen
import com.tiochepe.delivery.presentation.detalle.DetallePedidoDialog
import com.tiochepe.delivery.presentation.detalle.DetallePedidoEvent
import com.tiochepe.delivery.presentation.seguimiento.SeguimientoClienteDialog
import com.tiochepe.delivery.presentation.seguimiento.SeguimientoClienteEvent
import com.tiochepe.delivery.presentation.login.LoginEvent
import com.tiochepe.delivery.presentation.login.LoginScreen
import com.tiochepe.delivery.presentation.login.LoginScreenState
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilScreen
import com.tiochepe.delivery.presentation.perfil.PerfilSection
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreen
import com.tiochepe.delivery.presentation.register.RegisterEvent
import com.tiochepe.delivery.presentation.register.RegisterScreen
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreen
import com.tiochepe.delivery.presentation.screen.LocalAbrirDetallePedido
import com.tiochepe.delivery.presentation.session.SessionRouter

/** Modulo a mostrar: el elegido o, si no hay ninguno, el que corresponde al rol de la sesion. */
internal fun moduloActivo(seleccionado: DemoModule, session: AuthSession): DemoModule =
    if (seleccionado == DemoModule.SELECTOR) SessionRouter.moduleFor(session.rol) else seleccionado

/**
 * M9: navegacion de la app. Sin sesion muestra completar perfil, registro o login;
 * con sesion abre directamente el modulo de su rol (sin selector visible).
 */
@Composable
internal fun AppNavegacion(
    holders: AppStateHolders,
    loginState: LoginScreenState,
    appState: AppScreenState,
    message: MutableState<String?>,
    showRegister: MutableState<Boolean>
) {
    val session = (loginState.sessionState as? SessionState.Authenticated)?.session
    if (session == null) {
        PantallaSinSesion(holders, loginState, message, showRegister)
    } else {
        ModuloDeSesion(holders, session, moduloActivo(appState.selectedModule, session), message.value)
    }
}

@Composable
private fun PantallaSinSesion(
    holders: AppStateHolders,
    loginState: LoginScreenState,
    message: MutableState<String?>,
    showRegister: MutableState<Boolean>
) {
    val registerState by holders.register.state.collectAsState()
    val completarPerfilState by holders.completarPerfil.state.collectAsState()
    if (loginState.perfilPendiente) {
        CompletarPerfilScreen(
            state = completarPerfilState,
            message = message.value,
            onEvent = holders.completarPerfil::onEvent,
            onCancel = { holders.login.onEvent(LoginEvent.SignOut) }
        )
    } else if (showRegister.value) {
        RegisterScreen(
            state = registerState,
            onEvent = holders.register::onEvent,
            onBackToLogin = {
                holders.register.onEvent(RegisterEvent.Reset)
                showRegister.value = false
                message.value = null
            }
        )
    } else {
        LoginScreen(
            state = loginState,
            onEvent = holders.login::onEvent,
            onRegisterRequested = {
                holders.register.onEvent(RegisterEvent.Reset)
                showRegister.value = true
                message.value = null
            }
        )
    }
}

@Composable
private fun ModuloDeSesion(
    holders: AppStateHolders,
    session: AuthSession,
    module: DemoModule,
    message: String?
) {
    val clienteState by holders.cliente.state.collectAsState()
    val perfilState by holders.perfil.state.collectAsState()
    val recepcionState by holders.recepcion.state.collectAsState()
    val cocinaState by holders.cocina.state.collectAsState()
    val repartidorState by holders.repartidor.state.collectAsState()
    val administradorState by holders.administrador.state.collectAsState()
    val reportesState by holders.reportes.state.collectAsState()
    val detallePedidoState by holders.detallePedido.state.collectAsState()
    val seguimientoClienteState by holders.seguimientoCliente.state.collectAsState()

    val sessionName = session.nombre
    val sessionRole = SessionRouter.roleLabel(session.rol)
    val signOut = { holders.login.onEvent(LoginEvent.SignOut) }
    val abrirDetalle: (String) -> Unit = { pedidoId ->
        holders.detallePedido.onEvent(DetallePedidoEvent.Abrir(pedidoId, session.rol))
    }
    CompositionLocalProvider(LocalAbrirDetallePedido provides abrirDetalle) {
        when (module) {
            DemoModule.SELECTOR -> Unit
            DemoModule.CLIENTE -> ClienteScreen(
                state = clienteState,
                message = message,
                onBack = null,
                sessionName = sessionName,
                sessionRole = sessionRole,
                onSignOut = signOut,
                perfilContent = { PerfilSection(state = perfilState, onEvent = holders.perfil::onEvent) },
                onVerEnMapa = { pedidoId -> holders.seguimientoCliente.onEvent(SeguimientoClienteEvent.Abrir(pedidoId)) },
                onEvent = holders.cliente::onEvent
            )
            DemoModule.RECEPCION -> RecepcionScreen(
                state = recepcionState,
                message = message,
                onBack = null,
                sessionName = sessionName,
                sessionRole = sessionRole,
                onSignOut = signOut,
                onEvent = holders.recepcion::onEvent
            )
            DemoModule.COCINA -> CocinaScreen(
                state = cocinaState,
                message = message,
                onBack = null,
                sessionName = sessionName,
                sessionRole = sessionRole,
                onSignOut = signOut,
                onEvent = holders.cocina::onEvent
            )
            DemoModule.REPARTIDOR -> RepartidorScreen(
                state = repartidorState,
                message = message,
                onBack = null,
                sessionName = sessionName,
                sessionRole = sessionRole,
                onSignOut = signOut,
                onEvent = holders.repartidor::onEvent
            )
            DemoModule.ADMINISTRADOR -> AdministradorScreen(
                state = administradorState,
                message = message,
                onBack = null,
                sessionName = sessionName,
                sessionRole = sessionRole,
                onSignOut = signOut,
                reportes = reportesState,
                onReportesEvent = holders.reportes::onEvent,
                onEvent = holders.administrador::onEvent
            )
        }
    }
    DetallePedidoDialog(state = detallePedidoState, onEvent = holders.detallePedido::onEvent)
    SeguimientoClienteDialog(state = seguimientoClienteState, onEvent = holders.seguimientoCliente::onEvent)
}
