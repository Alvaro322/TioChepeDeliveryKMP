package com.tiochepe.delivery

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tiochepe.delivery.di.AppDependencies
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.domain.usecase.ActualizarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CompletarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarDireccionesUseCase
import com.tiochepe.delivery.domain.usecase.EliminarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.GuardarDireccionUseCase
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilEffect
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilEvent
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilScreen
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilStateHolder
import com.tiochepe.delivery.presentation.perfil.PerfilEffect
import com.tiochepe.delivery.presentation.perfil.PerfilEvent
import com.tiochepe.delivery.presentation.perfil.PerfilSection
import com.tiochepe.delivery.presentation.perfil.PerfilStateHolder
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.CerrarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarDisponibilidadProductoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarProductosAdminUseCase
import com.tiochepe.delivery.domain.usecase.EliminarProductoUseCase
import com.tiochepe.delivery.domain.usecase.GuardarProductoUseCase
import com.tiochepe.delivery.domain.usecase.EnviarRecuperacionContrasenaUseCase
import com.tiochepe.delivery.domain.usecase.IniciarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerPerfilActualUseCase
import com.tiochepe.delivery.domain.usecase.RegistrarClienteUseCase
import com.tiochepe.delivery.domain.usecase.RestaurarSesionUseCase
import com.tiochepe.delivery.presentation.admin.AdministradorScreen
import com.tiochepe.delivery.presentation.admin.AdministradorScreenEffect
import com.tiochepe.delivery.presentation.admin.AdministradorScreenEvent
import com.tiochepe.delivery.presentation.admin.AdministradorStateHolder
import com.tiochepe.delivery.presentation.admin.ReportesAdminEffect
import com.tiochepe.delivery.presentation.admin.ReportesAdminEvent
import com.tiochepe.delivery.presentation.admin.ReportesAdminStateHolder
import com.tiochepe.delivery.presentation.common.rememberCompartidorArchivos
import com.tiochepe.delivery.domain.usecase.ConsultarReporteVentasUseCase
import com.tiochepe.delivery.presentation.app.AppScreenEffect
import com.tiochepe.delivery.presentation.app.AppScreenEvent
import com.tiochepe.delivery.presentation.app.AppStateHolder
import com.tiochepe.delivery.presentation.app.DemoModule
import com.tiochepe.delivery.presentation.client.ClienteScreen
import com.tiochepe.delivery.presentation.client.ClienteScreenEffect
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.cocina.CocinaScreen
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEffect
import com.tiochepe.delivery.presentation.cocina.CocinaScreenEvent
import com.tiochepe.delivery.presentation.cocina.CocinaStateHolder
import com.tiochepe.delivery.presentation.detalle.DetallePedidoDialog
import com.tiochepe.delivery.presentation.detalle.DetallePedidoEvent
import com.tiochepe.delivery.presentation.detalle.DetallePedidoStateHolder
import com.tiochepe.delivery.presentation.screen.LocalAbrirDetallePedido
import com.tiochepe.delivery.presentation.login.LoginEffect
import com.tiochepe.delivery.presentation.login.LoginEvent
import com.tiochepe.delivery.presentation.login.LoginScreen
import com.tiochepe.delivery.presentation.login.LoginStateHolder
import com.tiochepe.delivery.presentation.register.RegisterEffect
import com.tiochepe.delivery.presentation.register.RegisterEvent
import com.tiochepe.delivery.presentation.register.RegisterScreen
import com.tiochepe.delivery.presentation.register.RegisterStateHolder
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreen
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEffect
import com.tiochepe.delivery.presentation.recepcion.RecepcionScreenEvent
import com.tiochepe.delivery.presentation.recepcion.RecepcionStateHolder
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreen
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEffect
import com.tiochepe.delivery.presentation.repartidor.RepartidorScreenEvent
import com.tiochepe.delivery.presentation.repartidor.RepartidorStateHolder
import com.tiochepe.delivery.presentation.session.SessionRouter
import com.tiochepe.delivery.presentation.theme.TioChepeTheme

@Composable
fun App(dependencies: AppDependencies? = null) {
    val scope = rememberCoroutineScope()
    val appDependencies = remember { dependencies ?: AppDependencies.fake() }
    val productRepository = appDependencies.productRepository
    val orderRepository = appDependencies.orderRepository

    val iniciarSesion = remember(appDependencies) {
        IniciarSesionUseCase(appDependencies.authRepository, appDependencies.userRepository)
    }
    val obtenerPerfilActual = remember(appDependencies) {
        ObtenerPerfilActualUseCase(appDependencies.authRepository, appDependencies.userRepository)
    }
    val restaurarSesion = remember(appDependencies, obtenerPerfilActual) {
        RestaurarSesionUseCase(appDependencies.authRepository, obtenerPerfilActual)
    }
    val cerrarSesion = remember(appDependencies) { CerrarSesionUseCase(appDependencies.authRepository) }
    val enviarRecuperacionContrasena = remember(appDependencies) {
        EnviarRecuperacionContrasenaUseCase(appDependencies.authRepository)
    }
    val registrarCliente = remember(appDependencies) {
        RegistrarClienteUseCase(appDependencies.authRepository, appDependencies.userRepository)
    }

    // M7: perfil y direcciones guardadas.
    val direccionRepository = appDependencies.direccionRepository
    val completarPerfil = remember(appDependencies) {
        CompletarPerfilUseCase(appDependencies.authRepository, appDependencies.userRepository)
    }
    val actualizarPerfil = remember(appDependencies) {
        ActualizarPerfilUseCase(appDependencies.authRepository, appDependencies.userRepository)
    }
    val consultarDirecciones = remember(appDependencies) {
        ConsultarDireccionesUseCase(appDependencies.authRepository, direccionRepository)
    }
    val guardarDireccion = remember(appDependencies) {
        GuardarDireccionUseCase(appDependencies.authRepository, direccionRepository)
    }
    val eliminarDireccion = remember(appDependencies) {
        EliminarDireccionUseCase(appDependencies.authRepository, direccionRepository)
    }

    val cargarCatalogo = remember(productRepository) { CargarCatalogoUseCase(productRepository) }
    val agregarProducto = remember(productRepository) { AgregarProductoUseCase(productRepository) }
    val cambiarCantidad = remember { CambiarCantidadCarritoUseCase() }
    val confirmarPedido = remember(orderRepository, productRepository) {
        ConfirmarPedidoUseCase(orderRepository, productRepository = productRepository)
    }
    val consultarPedidosPorRol = remember(orderRepository) { ConsultarPedidosPorRolUseCase(orderRepository) }
    val consultarPedidosRecepcion = remember(orderRepository) { ConsultarPedidosRecepcionUseCase(orderRepository) }
    val cambiarEstadoPedido = remember(orderRepository) { CambiarEstadoPedidoUseCase(orderRepository) }
    val consultarResumenAdministrador = remember(productRepository, orderRepository) {
        ConsultarResumenAdministradorUseCase(productRepository, orderRepository)
    }
    val consultarPedidosAdmin = remember(orderRepository) { ConsultarPedidosAdminUseCase(orderRepository) }
    val obtenerDetallePedido = remember(orderRepository) { ObtenerDetallePedidoUseCase(orderRepository) }
    val consultarProductosAdmin = remember(productRepository) { ConsultarProductosAdminUseCase(productRepository) }
    val guardarProducto = remember(productRepository) { GuardarProductoUseCase(productRepository) }
    val cambiarDisponibilidadProducto = remember(productRepository) { CambiarDisponibilidadProductoUseCase(productRepository) }
    val eliminarProducto = remember(productRepository) { EliminarProductoUseCase(productRepository) }
    val consultarReporteVentas = remember(orderRepository) { ConsultarReporteVentasUseCase(orderRepository) }
    val compartidorArchivos = rememberCompartidorArchivos()

    val loginStateHolder = remember {
        LoginStateHolder(
            iniciarSesion = iniciarSesion,
            enviarRecuperacionContrasena = enviarRecuperacionContrasena,
            restaurarSesion = restaurarSesion,
            cerrarSesion = cerrarSesion,
            scope = scope
        )
    }
    val registerStateHolder = remember {
        RegisterStateHolder(
            registrarCliente = registrarCliente,
            scope = scope
        )
    }
    val appStateHolder = remember { AppStateHolder(scope = scope) }
    val clienteStateHolder = remember {
        ClienteStateHolder(
            cargarCatalogo = cargarCatalogo,
            agregarProducto = agregarProducto,
            cambiarCantidad = cambiarCantidad,
            confirmarPedido = confirmarPedido,
            consultarPedidos = consultarPedidosPorRol,
            consultarDirecciones = consultarDirecciones,
            scope = scope
        )
    }
    val perfilStateHolder = remember {
        PerfilStateHolder(
            actualizarPerfil = actualizarPerfil,
            consultarDirecciones = consultarDirecciones,
            guardarDireccion = guardarDireccion,
            eliminarDireccion = eliminarDireccion,
            scope = scope
        )
    }
    val completarPerfilStateHolder = remember {
        CompletarPerfilStateHolder(completarPerfil = completarPerfil, scope = scope)
    }
    val recepcionStateHolder = remember {
        RecepcionStateHolder(
            consultarPedidos = consultarPedidosRecepcion,
            cambiarEstadoPedido = cambiarEstadoPedido,
            scope = scope
        )
    }
    val cocinaStateHolder = remember {
        CocinaStateHolder(
            consultarPedidos = consultarPedidosPorRol,
            cambiarEstadoPedido = cambiarEstadoPedido,
            scope = scope
        )
    }
    val repartidorStateHolder = remember {
        RepartidorStateHolder(
            consultarPedidos = consultarPedidosPorRol,
            cambiarEstadoPedido = cambiarEstadoPedido,
            scope = scope
        )
    }
    val administradorStateHolder = remember {
        AdministradorStateHolder(
            consultarResumen = consultarResumenAdministrador,
            consultarPedidosAdmin = consultarPedidosAdmin,
            consultarProductos = consultarProductosAdmin,
            guardarProducto = guardarProducto,
            cambiarDisponibilidad = cambiarDisponibilidadProducto,
            eliminarProducto = eliminarProducto,
            scope = scope
        )
    }
    val reportesStateHolder = remember {
        ReportesAdminStateHolder(
            consultarReporte = consultarReporteVentas,
            scope = scope
        )
    }

    val detallePedidoStateHolder = remember {
        DetallePedidoStateHolder(obtenerDetallePedido = obtenerDetallePedido, scope = scope)
    }

    fun clearModuleStates() {
        detallePedidoStateHolder.clearPrivateState()
        clienteStateHolder.clearPrivateState()
        perfilStateHolder.clearPrivateState()
        recepcionStateHolder.clearPrivateState()
        cocinaStateHolder.clearPrivateState()
        repartidorStateHolder.clearPrivateState()
        administradorStateHolder.clearPrivateState()
        reportesStateHolder.clearPrivateState()
    }

    val loginState by loginStateHolder.state.collectAsState()
    val registerState by registerStateHolder.state.collectAsState()
    val appState by appStateHolder.state.collectAsState()
    val clienteState by clienteStateHolder.state.collectAsState()
    val recepcionState by recepcionStateHolder.state.collectAsState()
    val cocinaState by cocinaStateHolder.state.collectAsState()
    val repartidorState by repartidorStateHolder.state.collectAsState()
    val administradorState by administradorStateHolder.state.collectAsState()
    val reportesState by reportesStateHolder.state.collectAsState()
    val detallePedidoState by detallePedidoStateHolder.state.collectAsState()
    val perfilState by perfilStateHolder.state.collectAsState()
    val completarPerfilState by completarPerfilStateHolder.state.collectAsState()
    var message by remember { mutableStateOf<String?>(null) }
    var showRegister by remember { mutableStateOf(false) }

    LaunchedEffect(loginStateHolder) {
        loginStateHolder.onEvent(LoginEvent.RestoreSession)
    }

    // M7: la clave es el uid (no toda la sesion) para que editar el perfil no recargue el modulo.
    val sessionUserId = (loginState.sessionState as? SessionState.Authenticated)?.session?.userId
    LaunchedEffect(appState.selectedModule, sessionUserId) {
        message = null
        val session = (loginState.sessionState as? SessionState.Authenticated)?.session ?: return@LaunchedEffect
        val module = if (appState.selectedModule == DemoModule.SELECTOR) {
            SessionRouter.moduleFor(session.rol)
        } else {
            appState.selectedModule
        }
        when (module) {
            DemoModule.SELECTOR -> Unit
            DemoModule.CLIENTE -> {
                clienteStateHolder.onEvent(ClienteScreenEvent.Load)
                perfilStateHolder.onEvent(PerfilEvent.Cargar(session.nombre, session.correo, session.telefono))
            }
            DemoModule.RECEPCION -> recepcionStateHolder.onEvent(RecepcionScreenEvent.Load)
            DemoModule.COCINA -> cocinaStateHolder.onEvent(CocinaScreenEvent.Load)
            DemoModule.REPARTIDOR -> repartidorStateHolder.onEvent(RepartidorScreenEvent.Load)
            DemoModule.ADMINISTRADOR -> {
                administradorStateHolder.onEvent(AdministradorScreenEvent.Load)
                reportesStateHolder.onEvent(ReportesAdminEvent.Cargar)
            }
        }
    }

    LaunchedEffect(loginStateHolder) {
        loginStateHolder.effects.collect { effect ->
            when (effect) {
                is LoginEffect.ShowMessage -> message = effect.message
                is LoginEffect.NavigateToModule -> {
                    showRegister = false
                    appStateHolder.onEvent(AppScreenEvent.SelectModule(effect.module))
                }
                LoginEffect.SessionClosed -> {
                    showRegister = false
                    clearModuleStates()
                    appStateHolder.onEvent(AppScreenEvent.BackToSelector)
                    message = null
                }
            }
        }
    }
    LaunchedEffect(loginState.perfilPendiente) {
        if (loginState.perfilPendiente) completarPerfilStateHolder.onEvent(CompletarPerfilEvent.Iniciar)
    }
    LaunchedEffect(completarPerfilStateHolder) {
        completarPerfilStateHolder.effects.collect { effect ->
            when (effect) {
                is CompletarPerfilEffect.ShowMessage -> message = effect.message
                is CompletarPerfilEffect.Completado -> loginStateHolder.onEvent(LoginEvent.AcceptRegisteredSession(effect.session))
            }
        }
    }
    LaunchedEffect(perfilStateHolder) {
        perfilStateHolder.effects.collect { effect ->
            when (effect) {
                is PerfilEffect.ShowMessage -> message = effect.message
                is PerfilEffect.PerfilActualizado -> loginStateHolder.onEvent(LoginEvent.PerfilActualizado(effect.nombre, effect.telefono))
                PerfilEffect.DireccionesCambiadas -> clienteStateHolder.onEvent(ClienteScreenEvent.ReloadSavedAddresses)
            }
        }
    }
    LaunchedEffect(registerStateHolder) {
        registerStateHolder.effects.collect { effect ->
            when (effect) {
                is RegisterEffect.ShowMessage -> message = effect.message
                is RegisterEffect.Registered -> {
                    showRegister = false
                    loginStateHolder.onEvent(LoginEvent.AcceptRegisteredSession(effect.session))
                }
            }
        }
    }
    LaunchedEffect(appStateHolder) {
        appStateHolder.effects.collect { effect ->
            when (effect) {
                is AppScreenEffect.NavigateToModule -> {
                    message = when (effect.module) {
                        DemoModule.SELECTOR -> null
                        else -> "Módulo ${effect.module.title} cargado."
                    }
                }
            }
        }
    }
    LaunchedEffect(clienteStateHolder) {
        clienteStateHolder.effects.collect { effect ->
            when (effect) {
                is ClienteScreenEffect.ShowMessage -> message = effect.message
            }
        }
    }
    LaunchedEffect(recepcionStateHolder) {
        recepcionStateHolder.effects.collect { effect ->
            when (effect) {
                is RecepcionScreenEffect.ShowMessage -> message = effect.message
            }
        }
    }
    LaunchedEffect(cocinaStateHolder) {
        cocinaStateHolder.effects.collect { effect ->
            when (effect) {
                is CocinaScreenEffect.ShowMessage -> message = effect.message
            }
        }
    }
    LaunchedEffect(repartidorStateHolder) {
        repartidorStateHolder.effects.collect { effect ->
            when (effect) {
                is RepartidorScreenEffect.ShowMessage -> message = effect.message
            }
        }
    }
    LaunchedEffect(administradorStateHolder) {
        administradorStateHolder.effects.collect { effect ->
            when (effect) {
                is AdministradorScreenEffect.ShowMessage -> message = effect.message
            }
        }
    }
    LaunchedEffect(reportesStateHolder) {
        reportesStateHolder.effects.collect { effect ->
            when (effect) {
                is ReportesAdminEffect.ShowMessage -> message = effect.message
                is ReportesAdminEffect.CompartirCsv -> {
                    val compartido = compartidorArchivos.compartirCsv(effect.archivo.nombreArchivo, effect.archivo.contenido)
                    if (!compartido) message = ReportesAdminStateHolder.MENSAJE_EXPORTAR_NO_DISPONIBLE
                }
            }
        }
    }

    TioChepeTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val session = (loginState.sessionState as? SessionState.Authenticated)?.session
            if (session == null) {
                if (loginState.perfilPendiente) {
                    CompletarPerfilScreen(
                        state = completarPerfilState,
                        message = message,
                        onEvent = completarPerfilStateHolder::onEvent,
                        onCancel = { loginStateHolder.onEvent(LoginEvent.SignOut) }
                    )
                } else if (showRegister) {
                    RegisterScreen(
                        state = registerState,
                        onEvent = registerStateHolder::onEvent,
                        onBackToLogin = {
                            registerStateHolder.onEvent(RegisterEvent.Reset)
                            showRegister = false
                            message = null
                        }
                    )
                } else {
                    LoginScreen(
                        state = loginState,
                        onEvent = loginStateHolder::onEvent,
                        onRegisterRequested = {
                            registerStateHolder.onEvent(RegisterEvent.Reset)
                            showRegister = true
                            message = null
                        }
                    )
                }
            } else {
                val module = if (appState.selectedModule == DemoModule.SELECTOR) {
                    SessionRouter.moduleFor(session.rol)
                } else {
                    appState.selectedModule
                }
                val sessionName = session.nombre
                val sessionRole = SessionRouter.roleLabel(session.rol)
                val signOut = { loginStateHolder.onEvent(LoginEvent.SignOut) }
                val abrirDetalle: (String) -> Unit = { pedidoId ->
                    detallePedidoStateHolder.onEvent(DetallePedidoEvent.Abrir(pedidoId, session.rol))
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
                            perfilContent = { PerfilSection(state = perfilState, onEvent = perfilStateHolder::onEvent) },
                            onEvent = clienteStateHolder::onEvent
                        )
                        DemoModule.RECEPCION -> RecepcionScreen(
                            state = recepcionState,
                            message = message,
                            onBack = null,
                            sessionName = sessionName,
                            sessionRole = sessionRole,
                            onSignOut = signOut,
                            onEvent = recepcionStateHolder::onEvent
                        )
                        DemoModule.COCINA -> CocinaScreen(
                            state = cocinaState,
                            message = message,
                            onBack = null,
                            sessionName = sessionName,
                            sessionRole = sessionRole,
                            onSignOut = signOut,
                            onEvent = cocinaStateHolder::onEvent
                        )
                        DemoModule.REPARTIDOR -> RepartidorScreen(
                            state = repartidorState,
                            message = message,
                            onBack = null,
                            sessionName = sessionName,
                            sessionRole = sessionRole,
                            onSignOut = signOut,
                            onEvent = repartidorStateHolder::onEvent
                        )
                        DemoModule.ADMINISTRADOR -> AdministradorScreen(
                            state = administradorState,
                            message = message,
                            onBack = null,
                            sessionName = sessionName,
                            sessionRole = sessionRole,
                            onSignOut = signOut,
                            reportes = reportesState,
                            onReportesEvent = reportesStateHolder::onEvent,
                            onEvent = administradorStateHolder::onEvent
                        )
                    }
                }
                DetallePedidoDialog(state = detallePedidoState, onEvent = detallePedidoStateHolder::onEvent)
            }
        }
    }
}
