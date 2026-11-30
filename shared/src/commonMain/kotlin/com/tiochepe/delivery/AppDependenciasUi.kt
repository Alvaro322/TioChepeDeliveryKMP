package com.tiochepe.delivery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.tiochepe.delivery.di.AppDependencies
import com.tiochepe.delivery.domain.usecase.ActualizarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarDisponibilidadProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarEstadoPedidoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.CerrarSesionUseCase
import com.tiochepe.delivery.domain.usecase.CompletarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarDireccionesUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosRecepcionUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarProductosAdminUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarReporteVentasUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarResumenAdministradorUseCase
import com.tiochepe.delivery.domain.usecase.EliminarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.EliminarProductoUseCase
import com.tiochepe.delivery.domain.usecase.EnviarRecuperacionContrasenaUseCase
import com.tiochepe.delivery.domain.usecase.FinalizarSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.GuardarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.GuardarProductoUseCase
import com.tiochepe.delivery.domain.usecase.IniciarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerDetallePedidoUseCase
import com.tiochepe.delivery.domain.usecase.ObservarSeguimientoUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerUsuarioActualIdUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerPerfilActualUseCase
import com.tiochepe.delivery.domain.usecase.RegistrarClienteUseCase
import com.tiochepe.delivery.domain.usecase.RestaurarSesionUseCase
import com.tiochepe.delivery.presentation.admin.AdministradorStateHolder
import com.tiochepe.delivery.presentation.admin.ReportesAdminStateHolder
import com.tiochepe.delivery.presentation.app.AppStateHolder
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.cocina.CocinaStateHolder
import com.tiochepe.delivery.presentation.detalle.DetallePedidoStateHolder
import com.tiochepe.delivery.presentation.login.LoginStateHolder
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilStateHolder
import com.tiochepe.delivery.presentation.perfil.PerfilStateHolder
import com.tiochepe.delivery.presentation.recepcion.RecepcionStateHolder
import com.tiochepe.delivery.presentation.register.RegisterStateHolder
import com.tiochepe.delivery.presentation.repartidor.RepartidorStateHolder
import com.tiochepe.delivery.presentation.seguimiento.SeguimientoClienteStateHolder
import kotlinx.coroutines.CoroutineScope

/** M9: todos los StateHolders de la app, ya ensamblados con sus casos de uso. */
internal class AppStateHolders(
    val login: LoginStateHolder,
    val register: RegisterStateHolder,
    val app: AppStateHolder,
    val cliente: ClienteStateHolder,
    val perfil: PerfilStateHolder,
    val completarPerfil: CompletarPerfilStateHolder,
    val recepcion: RecepcionStateHolder,
    val cocina: CocinaStateHolder,
    val repartidor: RepartidorStateHolder,
    val administrador: AdministradorStateHolder,
    val reportes: ReportesAdminStateHolder,
    val detallePedido: DetallePedidoStateHolder,
    val seguimientoCliente: SeguimientoClienteStateHolder
) {
    /** Limpia los datos privados de cada modulo al cerrar sesion. */
    fun clearModuleStates() {
        detallePedido.clearPrivateState()
        seguimientoCliente.clearPrivateState()
        cliente.clearPrivateState()
        perfil.clearPrivateState()
        recepcion.clearPrivateState()
        cocina.clearPrivateState()
        repartidor.clearPrivateState()
        administrador.clearPrivateState()
        reportes.clearPrivateState()
    }
}

/** Crea los StateHolders una sola vez por composicion de [App]. */
@Composable
internal fun rememberAppStateHolders(appDependencies: AppDependencies, scope: CoroutineScope): AppStateHolders =
    remember { crearAppStateHolders(appDependencies, scope) }

/** Ensamblaje de dependencias: repositorios -> casos de uso -> StateHolders. */
internal fun crearAppStateHolders(appDependencies: AppDependencies, scope: CoroutineScope): AppStateHolders {
    val authRepository = appDependencies.authRepository
    val userRepository = appDependencies.userRepository
    val productRepository = appDependencies.productRepository
    val orderRepository = appDependencies.orderRepository
    // M7: perfil y direcciones guardadas.
    val direccionRepository = appDependencies.direccionRepository

    val obtenerPerfilActual = ObtenerPerfilActualUseCase(authRepository, userRepository)
    val consultarDirecciones = ConsultarDireccionesUseCase(authRepository, direccionRepository)
    val consultarPedidosPorRol = ConsultarPedidosPorRolUseCase(orderRepository)
    val cambiarEstadoPedido = CambiarEstadoPedidoUseCase(orderRepository)
    // M11B: seguimiento en vivo del repartidor.
    val seguimientoRepository = appDependencies.seguimientoRepository
    val finalizarSeguimiento = FinalizarSeguimientoUseCase(seguimientoRepository)
    val obtenerDetallePedido = ObtenerDetallePedidoUseCase(orderRepository)

    return AppStateHolders(
        login = LoginStateHolder(
            iniciarSesion = IniciarSesionUseCase(authRepository, userRepository),
            enviarRecuperacionContrasena = EnviarRecuperacionContrasenaUseCase(authRepository),
            restaurarSesion = RestaurarSesionUseCase(authRepository, obtenerPerfilActual),
            cerrarSesion = CerrarSesionUseCase(authRepository, finalizarSeguimiento),
            scope = scope
        ),
        register = RegisterStateHolder(
            registrarCliente = RegistrarClienteUseCase(authRepository, userRepository),
            scope = scope
        ),
        app = AppStateHolder(scope = scope),
        cliente = ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(productRepository),
            agregarProducto = AgregarProductoUseCase(productRepository),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orderRepository, productRepository = productRepository),
            consultarPedidos = consultarPedidosPorRol,
            consultarDirecciones = consultarDirecciones,
            scope = scope,
            obtenerUsuarioActualId = ObtenerUsuarioActualIdUseCase(authRepository)
        ),
        perfil = PerfilStateHolder(
            actualizarPerfil = ActualizarPerfilUseCase(authRepository, userRepository),
            consultarDirecciones = consultarDirecciones,
            guardarDireccion = GuardarDireccionUseCase(authRepository, direccionRepository),
            eliminarDireccion = EliminarDireccionUseCase(authRepository, direccionRepository),
            scope = scope
        ),
        completarPerfil = CompletarPerfilStateHolder(
            completarPerfil = CompletarPerfilUseCase(authRepository, userRepository),
            scope = scope
        ),
        recepcion = RecepcionStateHolder(
            consultarPedidos = ConsultarPedidosRecepcionUseCase(orderRepository),
            cambiarEstadoPedido = cambiarEstadoPedido,
            scope = scope
        ),
        cocina = CocinaStateHolder(
            consultarPedidos = consultarPedidosPorRol,
            cambiarEstadoPedido = cambiarEstadoPedido,
            scope = scope
        ),
        repartidor = RepartidorStateHolder(
            consultarPedidos = consultarPedidosPorRol,
            cambiarEstadoPedido = cambiarEstadoPedido,
            scope = scope,
            finalizarSeguimiento = finalizarSeguimiento
        ),
        administrador = AdministradorStateHolder(
            consultarResumen = ConsultarResumenAdministradorUseCase(productRepository, orderRepository),
            consultarPedidosAdmin = ConsultarPedidosAdminUseCase(orderRepository),
            consultarProductos = ConsultarProductosAdminUseCase(productRepository),
            guardarProducto = GuardarProductoUseCase(productRepository),
            cambiarDisponibilidad = CambiarDisponibilidadProductoUseCase(productRepository),
            eliminarProducto = EliminarProductoUseCase(productRepository),
            scope = scope
        ),
        reportes = ReportesAdminStateHolder(
            consultarReporte = ConsultarReporteVentasUseCase(orderRepository),
            scope = scope
        ),
        detallePedido = DetallePedidoStateHolder(
            obtenerDetallePedido = obtenerDetallePedido,
            scope = scope
        ),
        seguimientoCliente = SeguimientoClienteStateHolder(
            obtenerDetallePedido = obtenerDetallePedido,
            observarSeguimiento = ObservarSeguimientoUseCase(seguimientoRepository),
            scope = scope
        )
    )
}
