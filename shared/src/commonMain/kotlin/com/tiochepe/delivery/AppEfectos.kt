package com.tiochepe.delivery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.presentation.admin.AdministradorScreenEffect
import com.tiochepe.delivery.presentation.admin.AdministradorScreenEvent
import com.tiochepe.delivery.presentation.admin.ReportesAdminEffect
import com.tiochepe.delivery.presentation.admin.ReportesAdminEvent
import com.tiochepe.delivery.presentation.admin.ReportesAdminStateHolder
import com.tiochepe.delivery.presentation.app.AppScreenEffect
import com.tiochepe.delivery.presentation.app.AppScreenEvent
import com.tiochepe.delivery.presentation.app.AppScreenState
import com.tiochepe.delivery.presentation.app.DemoModule
import com.tiochepe.delivery.presentation.client.ClienteScreenEffect
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEffect
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEvent
import com.tiochepe.delivery.presentation.common.CompartidorArchivos
import com.tiochepe.delivery.presentation.common.rememberControladorSeguimiento
import com.tiochepe.delivery.presentation.login.LoginEffect
import com.tiochepe.delivery.presentation.login.LoginEvent
import com.tiochepe.delivery.presentation.login.LoginScreenState
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilEffect
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilEvent
import com.tiochepe.delivery.presentation.perfil.PerfilEffect
import com.tiochepe.delivery.presentation.perfil.PerfilEvent
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEffect
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEvent
import com.tiochepe.delivery.presentation.register.RegisterEffect
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEffect
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEvent

/**
 * M9: manejo de efectos de la app. Restaura la sesion, carga el modulo activo y
 * convierte los efectos de cada StateHolder en mensajes o navegacion.
 */
@Composable
internal fun AppEfectos(
    holders: AppStateHolders,
    loginState: LoginScreenState,
    appState: AppScreenState,
    compartidorArchivos: CompartidorArchivos,
    message: MutableState<String?>,
    showRegister: MutableState<Boolean>
) {
    LaunchedEffect(holders.login) {
        holders.login.onEvent(LoginEvent.RestoreSession)
    }

    // M11B: el repartidor comparte su ubicacion solo mientras tiene pedidos en_camino.
    // Al entregar o cerrar sesion el conjunto queda vacio y el servicio se detiene.
    val controladorSeguimiento = rememberControladorSeguimiento()
    val repartidorState by holders.repartidor.state.collectAsState()
    LaunchedEffect(repartidorState.pedidosEnSeguimiento) {
        controladorSeguimiento.actualizar(repartidorState.pedidosEnSeguimiento) { aviso -> message.value = aviso }
    }

    // M7: la clave es el uid (no toda la sesion) para que editar el perfil no recargue el modulo.
    val sessionUserId = (loginState.sessionState as? SessionState.Authenticated)?.session?.userId
    LaunchedEffect(appState.selectedModule, sessionUserId) {
        message.value = null
        val session = (holders.login.state.value.sessionState as? SessionState.Authenticated)?.session
            ?: return@LaunchedEffect
        when (moduloActivo(holders.app.state.value.selectedModule, session)) {
            DemoModule.SELECTOR -> Unit
            DemoModule.CLIENTE -> {
                holders.cliente.onEvent(ClienteScreenEvent.Load)
                holders.perfil.onEvent(PerfilEvent.Cargar(session.nombre, session.correo, session.telefono))
            }
            DemoModule.RECEPCION -> holders.recepcion.onEvent(RecepcionScreenEvent.Load)
            DemoModule.COCINA -> holders.cocina.onEvent(CocinaScreenEvent.Load)
            DemoModule.REPARTIDOR -> holders.repartidor.onEvent(RepartidorScreenEvent.Load)
            DemoModule.ADMINISTRADOR -> {
                holders.administrador.onEvent(AdministradorScreenEvent.Load)
                holders.reportes.onEvent(ReportesAdminEvent.Cargar)
            }
        }
    }

    LaunchedEffect(holders.login) {
        holders.login.effects.collect { effect ->
            when (effect) {
                is LoginEffect.ShowMessage -> message.value = effect.message
                is LoginEffect.NavigateToModule -> {
                    showRegister.value = false
                    holders.app.onEvent(AppScreenEvent.SelectModule(effect.module))
                }
                LoginEffect.SessionClosed -> {
                    showRegister.value = false
                    holders.clearModuleStates()
                    holders.app.onEvent(AppScreenEvent.BackToSelector)
                    message.value = null
                }
            }
        }
    }
    LaunchedEffect(loginState.perfilPendiente) {
        if (loginState.perfilPendiente) holders.completarPerfil.onEvent(CompletarPerfilEvent.Iniciar)
    }
    LaunchedEffect(holders.completarPerfil) {
        holders.completarPerfil.effects.collect { effect ->
            when (effect) {
                is CompletarPerfilEffect.ShowMessage -> message.value = effect.message
                is CompletarPerfilEffect.Completado -> holders.login.onEvent(LoginEvent.AcceptRegisteredSession(effect.session))
            }
        }
    }
    LaunchedEffect(holders.perfil) {
        holders.perfil.effects.collect { effect ->
            when (effect) {
                is PerfilEffect.ShowMessage -> message.value = effect.message
                is PerfilEffect.PerfilActualizado -> holders.login.onEvent(LoginEvent.PerfilActualizado(effect.nombre, effect.telefono))
                PerfilEffect.DireccionesCambiadas -> holders.cliente.onEvent(ClienteScreenEvent.ReloadSavedAddresses)
            }
        }
    }
    LaunchedEffect(holders.register) {
        holders.register.effects.collect { effect ->
            when (effect) {
                is RegisterEffect.ShowMessage -> message.value = effect.message
                is RegisterEffect.Registered -> {
                    showRegister.value = false
                    holders.login.onEvent(LoginEvent.AcceptRegisteredSession(effect.session))
                }
            }
        }
    }
    LaunchedEffect(holders.app) {
        holders.app.effects.collect { effect ->
            when (effect) {
                is AppScreenEffect.NavigateToModule -> {
                    message.value = when (effect.module) {
                        DemoModule.SELECTOR -> null
                        else -> "Módulo ${effect.module.title} cargado."
                    }
                }
            }
        }
    }
    LaunchedEffect(holders.cliente) {
        holders.cliente.effects.collect { effect ->
            when (effect) {
                is ClienteScreenEffect.ShowMessage -> message.value = effect.message
            }
        }
    }
    LaunchedEffect(holders.recepcion) {
        holders.recepcion.effects.collect { effect ->
            when (effect) {
                is RecepcionScreenEffect.ShowMessage -> message.value = effect.message
            }
        }
    }
    LaunchedEffect(holders.cocina) {
        holders.cocina.effects.collect { effect ->
            when (effect) {
                is CocinaScreenEffect.ShowMessage -> message.value = effect.message
            }
        }
    }
    LaunchedEffect(holders.repartidor) {
        holders.repartidor.effects.collect { effect ->
            when (effect) {
                is RepartidorScreenEffect.ShowMessage -> message.value = effect.message
            }
        }
    }
    LaunchedEffect(holders.administrador) {
        holders.administrador.effects.collect { effect ->
            when (effect) {
                is AdministradorScreenEffect.ShowMessage -> message.value = effect.message
            }
        }
    }
    LaunchedEffect(holders.reportes) {
        holders.reportes.effects.collect { effect ->
            when (effect) {
                is ReportesAdminEffect.ShowMessage -> message.value = effect.message
                is ReportesAdminEffect.CompartirCsv -> {
                    val compartido = compartidorArchivos.compartirCsv(effect.archivo.nombreArchivo, effect.archivo.contenido)
                    if (!compartido) message.value = ReportesAdminStateHolder.MENSAJE_EXPORTAR_NO_DISPONIBLE
                }
            }
        }
    }
}
