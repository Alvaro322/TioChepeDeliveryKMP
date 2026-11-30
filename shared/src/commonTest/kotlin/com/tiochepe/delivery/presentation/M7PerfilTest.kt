package com.tiochepe.delivery.presentation

import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeDireccionRepository
import com.tiochepe.delivery.data.fake.FakeOrderRepository
import com.tiochepe.delivery.data.fake.FakeProductRepository
import com.tiochepe.delivery.data.fake.FakeUserRepository
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.domain.usecase.ActualizarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.AgregarProductoUseCase
import com.tiochepe.delivery.domain.usecase.CambiarCantidadCarritoUseCase
import com.tiochepe.delivery.domain.usecase.CargarCatalogoUseCase
import com.tiochepe.delivery.domain.usecase.CerrarSesionUseCase
import com.tiochepe.delivery.domain.usecase.CompletarPerfilUseCase
import com.tiochepe.delivery.domain.usecase.ConfirmarPedidoUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarDireccionesUseCase
import com.tiochepe.delivery.domain.usecase.ConsultarPedidosPorRolUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerUsuarioActualIdUseCase
import com.tiochepe.delivery.domain.usecase.EliminarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.EnviarRecuperacionContrasenaUseCase
import com.tiochepe.delivery.domain.usecase.GuardarDireccionUseCase
import com.tiochepe.delivery.domain.usecase.IniciarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerPerfilActualUseCase
import com.tiochepe.delivery.domain.usecase.RestaurarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ValidarTelefonoUseCase
import com.tiochepe.delivery.presentation.client.ClienteScreenEvent
import com.tiochepe.delivery.presentation.client.ClienteStateHolder
import com.tiochepe.delivery.presentation.login.LoginEvent
import com.tiochepe.delivery.presentation.login.LoginStateHolder
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilEffect
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilEvent
import com.tiochepe.delivery.presentation.perfil.CompletarPerfilStateHolder
import com.tiochepe.delivery.presentation.perfil.PerfilEffect
import com.tiochepe.delivery.presentation.perfil.PerfilEvent
import com.tiochepe.delivery.presentation.perfil.PerfilStateHolder
import com.tiochepe.delivery.presentation.register.RegisterEvent
import com.tiochepe.delivery.presentation.register.RegisterStateHolder
import com.tiochepe.delivery.domain.usecase.RegistrarClienteUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class M7PerfilTest {

    @Test
    fun login_sin_perfil_y_completar_perfil_abre_sesion_de_cliente() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        val login = loginHolder(this, auth, users)
        val completar = CompletarPerfilStateHolder(CompletarPerfilUseCase(auth, users), scope = this)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            completar.effects.collect { effect ->
                if (effect is CompletarPerfilEffect.Completado) login.onEvent(LoginEvent.AcceptRegisteredSession(effect.session))
            }
        }

        login.onEvent(LoginEvent.EmailChanged("incompleto@demo.local"))
        login.onEvent(LoginEvent.PasswordChanged("123456"))
        login.onEvent(LoginEvent.Submit)
        advanceUntilIdle()
        assertTrue(login.state.value.perfilPendiente)

        completar.onEvent(CompletarPerfilEvent.Iniciar)
        assertEquals("incompleto@demo.local", completar.state.value.correo)
        completar.onEvent(CompletarPerfilEvent.NombreChanged("Rosa Quispe"))
        completar.onEvent(CompletarPerfilEvent.TelefonoChanged("987-654-321"))
        assertEquals("987654321", completar.state.value.telefono)
        completar.onEvent(CompletarPerfilEvent.Guardar)
        advanceUntilIdle()

        val session = (login.state.value.sessionState as SessionState.Authenticated).session
        assertEquals("Rosa Quispe", session.nombre)
        assertEquals(false, login.state.value.perfilPendiente)
    }

    @Test
    fun completar_perfil_muestra_errores_por_campo() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        auth.signIn("incompleto@demo.local", "123456")
        val completar = CompletarPerfilStateHolder(CompletarPerfilUseCase(auth, users), scope = this)

        completar.onEvent(CompletarPerfilEvent.NombreChanged("Ro"))
        completar.onEvent(CompletarPerfilEvent.TelefonoChanged("812345678"))
        completar.onEvent(CompletarPerfilEvent.Guardar)
        advanceUntilIdle()

        assertTrue(completar.state.value.nombreError != null)
        assertEquals(ValidarTelefonoUseCase.MENSAJE_TELEFONO, completar.state.value.telefonoError)
        assertTrue(users.currentUsers().none { it.id == "cliente-incompleto" })
    }

    @Test
    fun cancelar_completar_perfil_cierra_sesion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val login = loginHolder(this, auth, FakeUserRepository(operationDelayMillis = 0L))
        login.onEvent(LoginEvent.EmailChanged("incompleto@demo.local"))
        login.onEvent(LoginEvent.PasswordChanged("123456"))
        login.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        login.onEvent(LoginEvent.SignOut)
        advanceUntilIdle()

        assertEquals(false, login.state.value.perfilPendiente)
        assertNull(auth.currentUserId.value)
    }

    @Test
    fun perfil_actualizado_cambia_el_nombre_de_la_sesion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        val login = loginHolder(this, auth, users)
        login.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        login.onEvent(LoginEvent.PasswordChanged("123456"))
        login.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        val perfil = perfilHolder(this, auth, users, FakeDireccionRepository(operationDelayMillis = 0L))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            perfil.effects.collect { effect ->
                if (effect is PerfilEffect.PerfilActualizado) login.onEvent(LoginEvent.PerfilActualizado(effect.nombre, effect.telefono))
            }
        }
        perfil.onEvent(PerfilEvent.Cargar("Cliente Demo", "cliente@demo.local", "999888777"))
        perfil.onEvent(PerfilEvent.NombreChanged("Cliente Editado"))
        perfil.onEvent(PerfilEvent.TelefonoChanged("912345678"))
        perfil.onEvent(PerfilEvent.GuardarPerfil)
        advanceUntilIdle()

        val session = (login.state.value.sessionState as SessionState.Authenticated).session
        assertEquals("Cliente Editado", session.nombre)
        assertEquals("912345678", session.telefono)
        assertEquals("Cliente Editado", users.currentUsers().single { it.id == "cliente-demo" }.nombre)
    }

    @Test
    fun perfil_guarda_edita_y_elimina_direcciones() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(initial = emptyMap(), operationDelayMillis = 0L)
        val perfil = perfilHolder(this, auth, FakeUserRepository(operationDelayMillis = 0L), repo)
        var cambios = 0
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            perfil.effects.collect { if (it == PerfilEffect.DireccionesCambiadas) cambios++ }
        }

        perfil.onEvent(PerfilEvent.Cargar("Cliente Demo", "cliente@demo.local", "999888777"))
        advanceUntilIdle()
        assertTrue(perfil.state.value.direccionesState is UiState.Empty)

        perfil.onEvent(PerfilEvent.AliasChanged("Casa"))
        perfil.onEvent(PerfilEvent.DireccionChanged("Av. Los Pinos 123"))
        perfil.onEvent(PerfilEvent.GuardarDireccion)
        advanceUntilIdle()
        val guardada = repo.direccionesDe("cliente-demo").single()
        assertEquals("", perfil.state.value.alias)

        perfil.onEvent(PerfilEvent.EditarDireccion(guardada.id))
        assertEquals("Casa", perfil.state.value.alias)
        perfil.onEvent(PerfilEvent.DireccionChanged("Av. Los Pinos 999"))
        perfil.onEvent(PerfilEvent.GuardarDireccion)
        advanceUntilIdle()
        assertEquals("Av. Los Pinos 999", repo.direccionesDe("cliente-demo").single().direccion)

        perfil.onEvent(PerfilEvent.EliminarDireccion(guardada.id))
        advanceUntilIdle()
        assertTrue(repo.direccionesDe("cliente-demo").isEmpty())
        assertTrue(perfil.state.value.direccionesState is UiState.Empty)
        assertEquals(3, cambios)
    }

    @Test
    fun perfil_no_guarda_direccion_sin_alias() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(initial = emptyMap(), operationDelayMillis = 0L)
        val perfil = perfilHolder(this, auth, FakeUserRepository(operationDelayMillis = 0L), repo)

        perfil.onEvent(PerfilEvent.DireccionChanged("Av. Los Pinos 123"))
        perfil.onEvent(PerfilEvent.GuardarDireccion)
        advanceUntilIdle()

        assertTrue(perfil.state.value.aliasError != null)
        assertTrue(repo.direccionesDe("cliente-demo").isEmpty())
    }

    @Test
    fun carrito_elige_direccion_guardada_o_escribe_una_nueva() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(operationDelayMillis = 0L)
        val products = FakeProductRepository(operationDelayMillis = 0L)
        val orders = FakeOrderRepository(operationDelayMillis = 0L)
        val cliente = ClienteStateHolder(
            cargarCatalogo = CargarCatalogoUseCase(products),
            agregarProducto = AgregarProductoUseCase(products),
            cambiarCantidad = CambiarCantidadCarritoUseCase(),
            confirmarPedido = ConfirmarPedidoUseCase(orders),
            consultarPedidos = ConsultarPedidosPorRolUseCase(orders),
            consultarDirecciones = ConsultarDireccionesUseCase(auth, repo),
            scope = holderScope(),
            loadDelayMillis = 0L,
            obtenerUsuarioActualId = ObtenerUsuarioActualIdUseCase(auth)
        )

        cliente.onEvent(ClienteScreenEvent.Load)
        advanceUntilIdle()
        assertEquals(listOf("Casa", "Trabajo"), cliente.state.value.direccionesGuardadas.map { it.alias })

        cliente.onEvent(ClienteScreenEvent.SelectSavedAddress("trabajo-demo"))
        assertEquals("Av. Tayacaja 456, Pampas, Tayacaja", cliente.state.value.direccionEntrega)
        assertEquals("Tercer piso", cliente.state.value.referenciaEntrega)
        assertEquals("trabajo-demo", cliente.state.value.direccionSeleccionadaId)

        cliente.onEvent(ClienteScreenEvent.DeliveryAddressChanged("Calle Nueva 1"))
        assertEquals("Calle Nueva 1", cliente.state.value.direccionEntrega)
        assertNull(cliente.state.value.direccionSeleccionadaId)

        cliente.onEvent(ClienteScreenEvent.AddProduct("pollo-cuarto"))
        advanceUntilIdle()
        cliente.onEvent(ClienteScreenEvent.SelectSavedAddress("casa-demo"))
        cliente.onEvent(ClienteScreenEvent.ConfirmOrder)
        advanceUntilIdle()

        // M5: la direccion elegida se copia a pedidos/{id}/privado/entrega.
        val entrega = orders.datosEntregaGuardados(orders.currentOrders().first().id)
        assertEquals("Jr. Bolognesi 123, Pampas, Tayacaja", entrega?.direccion)
        assertEquals("Frente al parque", entrega?.referencia)
        assertNull(cliente.state.value.direccionSeleccionadaId)
        cliente.clearPrivateState()
    }

    @Test
    fun registro_exige_celular_que_empiece_con_9() = runTest {
        val holder = RegisterStateHolder(
            RegistrarClienteUseCase(FakeAuthRepository(operationDelayMillis = 0L), FakeUserRepository(operationDelayMillis = 0L)),
            scope = this
        )
        holder.onEvent(RegisterEvent.NombreChanged("Ana Torres"))
        holder.onEvent(RegisterEvent.CorreoChanged("ana@correo.pe"))
        holder.onEvent(RegisterEvent.TelefonoChanged("812345678"))
        holder.onEvent(RegisterEvent.PasswordChanged("Segura123"))
        holder.onEvent(RegisterEvent.ConfirmPasswordChanged("Segura123"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertEquals(ValidarTelefonoUseCase.MENSAJE_TELEFONO, holder.state.value.telefonoError)
    }

    private fun loginHolder(scope: CoroutineScope, auth: FakeAuthRepository, users: FakeUserRepository) = LoginStateHolder(
        iniciarSesion = IniciarSesionUseCase(auth, users),
        enviarRecuperacionContrasena = EnviarRecuperacionContrasenaUseCase(auth),
        restaurarSesion = RestaurarSesionUseCase(auth, ObtenerPerfilActualUseCase(auth, users)),
        cerrarSesion = CerrarSesionUseCase(auth),
        scope = scope
    )

    private fun perfilHolder(
        scope: CoroutineScope,
        auth: FakeAuthRepository,
        users: FakeUserRepository,
        repo: FakeDireccionRepository
    ) = PerfilStateHolder(
        actualizarPerfil = ActualizarPerfilUseCase(auth, users),
        consultarDirecciones = ConsultarDireccionesUseCase(auth, repo),
        guardarDireccion = GuardarDireccionUseCase(auth, repo),
        eliminarDireccion = EliminarDireccionUseCase(auth, repo),
        scope = scope
    )
}
