package com.tiochepe.delivery.presentation.login

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeData
import com.tiochepe.delivery.data.fake.FakeUserRepository
import com.tiochepe.delivery.domain.model.AuthSession
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.model.SessionState
import com.tiochepe.delivery.domain.usecase.CerrarSesionUseCase
import com.tiochepe.delivery.domain.usecase.EnviarRecuperacionContrasenaUseCase
import com.tiochepe.delivery.domain.usecase.IniciarSesionUseCase
import com.tiochepe.delivery.domain.usecase.ObtenerPerfilActualUseCase
import com.tiochepe.delivery.domain.usecase.RestaurarSesionUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.app.DemoModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginStateHolderTest {
    @Test
    fun estado_inicial() = runTest {
        val holder = loginHolder(scope = this)

        assertTrue(holder.state.value.authState is UiState.Idle)
        assertTrue(holder.state.value.sessionState is SessionState.Unauthenticated)
        assertEquals("", holder.state.value.email)
        assertEquals("", holder.state.value.password)
    }

    @Test
    fun correo_vacio() = runTest {
        val holder = loginHolder(scope = this)

        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        assertEquals("Ingresa el correo.", holder.state.value.emailError)
        assertTrue(holder.state.value.authState is UiState.Idle)
    }

    @Test
    fun correo_invalido() = runTest {
        val holder = loginHolder(scope = this)

        holder.onEvent(LoginEvent.EmailChanged("correo-invalido"))
        holder.onEvent(LoginEvent.PasswordChanged("123456"))
        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        assertEquals("Ingresa un correo válido.", holder.state.value.emailError)
    }

    @Test
    fun contrasena_vacia() = runTest {
        val holder = loginHolder(scope = this)

        holder.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        assertEquals("Ingresa la contraseña.", holder.state.value.passwordError)
    }

    @Test
    fun login_correcto() = runTest {
        val holder = loginHolder(scope = this)
        var navigation: DemoModule? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is LoginEffect.NavigateToModule) navigation = effect.module
            }
        }

        loginCliente(holder)
        advanceUntilIdle()

        assertTrue(holder.state.value.authState is UiState.Success)
        assertTrue(holder.state.value.sessionState is SessionState.Authenticated)
        assertEquals(DemoModule.CLIENTE, navigation)
        assertEquals("", holder.state.value.password)
    }

    @Test
    fun credenciales_incorrectas() = runTest {
        val holder = loginHolder(scope = this)

        holder.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        holder.onEvent(LoginEvent.PasswordChanged("incorrecta"))
        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        assertError(holder, AppError.InvalidCredentials)
    }

    @Test
    fun perfil_inexistente() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        users.removeUser("cliente-demo")
        val holder = loginHolder(scope = this, auth = auth, users = users)

        loginCliente(holder)
        advanceUntilIdle()

        assertError(holder, AppError.MissingProfile)
        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun usuario_inactivo() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        val inactive = FakeData.usuarios.first { it.id == "cliente-demo" }.copy(activo = false)
        users.replaceUser(inactive)
        val holder = loginHolder(scope = this, auth = auth, users = users)

        loginCliente(holder)
        advanceUntilIdle()

        assertError(holder, AppError.InactiveUser)
        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun rol_invalido() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        users.setUserFailure("cliente-demo", AppError.InvalidRole)
        val holder = loginHolder(scope = this, auth = auth, users = users)

        loginCliente(holder)
        advanceUntilIdle()

        assertError(holder, AppError.InvalidRole)
        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun sin_conexion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        auth.setSignInFailure(AppError.NoConnection)
        val holder = loginHolder(scope = this, auth = auth)

        loginCliente(holder)
        advanceUntilIdle()

        assertError(holder, AppError.NoConnection)
    }

    @Test
    fun permiso_denegado() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L, readFailure = AppError.PermissionDenied)
        val holder = loginHolder(scope = this, auth = auth, users = users)

        loginCliente(holder)
        advanceUntilIdle()

        assertError(holder, AppError.PermissionDenied)
        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun doble_click_bloqueado() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 1_000L)
        val holder = loginHolder(scope = this, auth = auth)

        loginCliente(holder)
        runCurrent()
        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        assertEquals(1, auth.signInCallCount)
        assertTrue(holder.state.value.authState is UiState.Success)
    }

    @Test
    fun loading_bloquea_segunda_peticion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 1_000L)
        val holder = loginHolder(scope = this, auth = auth)

        loginCliente(holder)
        runCurrent()
        holder.onEvent(LoginEvent.Submit)

        assertTrue(holder.state.value.isBusy)
        assertTrue(holder.state.value.authState is UiState.Loading)
        assertEquals(1, auth.signInCallCount)

        advanceUntilIdle()
    }

    @Test
    fun restauracion_correcta() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val holder = loginHolder(scope = this, auth = auth)
        var navigation: DemoModule? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is LoginEffect.NavigateToModule) navigation = effect.module
            }
        }

        holder.onEvent(LoginEvent.RestoreSession)
        advanceUntilIdle()

        assertTrue(holder.state.value.authState is UiState.Success)
        assertEquals(DemoModule.CLIENTE, navigation)
    }

    @Test
    fun restauracion_con_perfil_inexistente() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        users.removeUser("cliente-demo")
        val holder = loginHolder(scope = this, auth = auth, users = users)

        holder.onEvent(LoginEvent.RestoreSession)
        advanceUntilIdle()

        assertError(holder, AppError.MissingProfile)
        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun restauracion_con_usuario_inactivo() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        users.replaceUser(FakeData.usuarios.first { it.id == "cliente-demo" }.copy(activo = false))
        val holder = loginHolder(scope = this, auth = auth, users = users)

        holder.onEvent(LoginEvent.RestoreSession)
        advanceUntilIdle()

        assertError(holder, AppError.InactiveUser)
        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun cierre_de_sesion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val holder = loginHolder(scope = this, auth = auth)

        loginCliente(holder)
        advanceUntilIdle()
        holder.onEvent(LoginEvent.SignOut)
        advanceUntilIdle()

        assertTrue(holder.state.value.sessionState is SessionState.Unauthenticated)
        assertEquals(1, auth.signOutCallCount)
        assertNull(auth.currentUserId.value)
    }

    @Test
    fun limpieza_del_estado_al_cerrar_sesion() = runTest {
        val holder = loginHolder(scope = this)

        loginCliente(holder)
        advanceUntilIdle()
        holder.onEvent(LoginEvent.SignOut)
        advanceUntilIdle()

        assertEquals("", holder.state.value.email)
        assertEquals("", holder.state.value.password)
        assertTrue(holder.state.value.authState is UiState.Idle)
    }

    @Test
    fun navegacion_al_administrador() = runTest {
        val holder = loginHolder(scope = this)
        var navigation: DemoModule? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is LoginEffect.NavigateToModule) navigation = effect.module
            }
        }

        holder.onEvent(LoginEvent.EmailChanged("admin@demo.local"))
        holder.onEvent(LoginEvent.PasswordChanged("123456"))
        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        val session = (holder.state.value.sessionState as SessionState.Authenticated).session
        assertEquals(RolUsuario.ADMIN, session.rol)
        assertEquals(DemoModule.ADMINISTRADOR, navigation)
    }

    @Test
    fun navegacion_al_cliente() = runTest {
        val holder = loginHolder(scope = this)
        var navigation: DemoModule? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is LoginEffect.NavigateToModule) navigation = effect.module
            }
        }

        loginCliente(holder)
        advanceUntilIdle()

        val session = (holder.state.value.sessionState as SessionState.Authenticated).session
        assertEquals(RolUsuario.CLIENTE, session.rol)
        assertEquals(DemoModule.CLIENTE, navigation)
    }

    @Test
    fun usuarios_demo_ios_appetize_navegan_a_su_modulo() = runTest {
        val cases = listOf(
            DemoLogin("cliente.test@tiochepe.com", RolUsuario.CLIENTE, DemoModule.CLIENTE),
            DemoLogin("recepcion.test@tiochepe.com", RolUsuario.RECEPCION, DemoModule.RECEPCION),
            DemoLogin("cocina.test@tiochepe.com", RolUsuario.COCINA, DemoModule.COCINA),
            DemoLogin("repartidor.test@tiochepe.com", RolUsuario.REPARTIDOR, DemoModule.REPARTIDOR),
            DemoLogin("admin.test@tiochepe.com", RolUsuario.ADMIN, DemoModule.ADMINISTRADOR)
        )

        cases.forEach { demo ->
            val holder = loginHolder(scope = this)
            var navigation: DemoModule? = null
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                holder.effects.collect { effect ->
                    if (effect is LoginEffect.NavigateToModule) navigation = effect.module
                }
            }

            holder.onEvent(LoginEvent.EmailChanged(demo.email))
            holder.onEvent(LoginEvent.PasswordChanged("TioChepe#2026"))
            holder.onEvent(LoginEvent.Submit)
            advanceUntilIdle()

            val session = (holder.state.value.sessionState as SessionState.Authenticated).session
            assertEquals(demo.role, session.rol)
            assertEquals(demo.module, navigation)
        }
    }

    @Test
    fun usuarios_demo_ios_appetize_rechazan_contrasena_distinta() = runTest {
        val holder = loginHolder(scope = this)

        holder.onEvent(LoginEvent.EmailChanged("recepcion.test@tiochepe.com"))
        holder.onEvent(LoginEvent.PasswordChanged("123456"))
        holder.onEvent(LoginEvent.Submit)
        advanceUntilIdle()

        assertError(holder, AppError.InvalidCredentials)
    }

    @Test
    fun sesion_registrada_navega_al_cliente() = runTest {
        val holder = loginHolder(scope = this)
        var navigation: DemoModule? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is LoginEffect.NavigateToModule) navigation = effect.module
            }
        }

        holder.onEvent(
            LoginEvent.AcceptRegisteredSession(
                AuthSession(
                    userId = "cliente-nuevo",
                    nombre = "Cliente Nuevo",
                    correo = "nuevo@demo.local",
                    telefono = "987654321",
                    rol = RolUsuario.CLIENTE
                )
            )
        )
        advanceUntilIdle()

        assertTrue(holder.state.value.sessionState is SessionState.Authenticated)
        assertEquals(DemoModule.CLIENTE, navigation)
    }

    @Test
    fun recuperacion_valida_correo_obligatorio() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val holder = loginHolder(scope = this, auth = auth)

        holder.onEvent(LoginEvent.ForgotPassword)
        advanceUntilIdle()

        assertEquals("Ingresa el correo.", holder.state.value.emailError)
        assertTrue(holder.state.value.passwordResetState is UiState.Idle)
        assertEquals(0, auth.passwordResetCallCount)
    }

    @Test
    fun recuperacion_valida_correo_invalido() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val holder = loginHolder(scope = this, auth = auth)

        holder.onEvent(LoginEvent.EmailChanged("correo-invalido"))
        holder.onEvent(LoginEvent.ForgotPassword)
        advanceUntilIdle()

        assertEquals("Ingresa un correo v\u00E1lido.", holder.state.value.emailError)
        assertEquals(0, auth.passwordResetCallCount)
    }

    @Test
    fun recuperacion_envia_correo_y_muestra_mensaje() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val holder = loginHolder(scope = this, auth = auth)
        var message: String? = null
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effect ->
                if (effect is LoginEffect.ShowMessage) message = effect.message
            }
        }

        holder.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        holder.onEvent(LoginEvent.ForgotPassword)
        advanceUntilIdle()

        assertTrue(holder.state.value.passwordResetState is UiState.Success)
        assertEquals(1, auth.passwordResetCallCount)
        assertTrue(message?.contains("restablecer") == true)
    }

    @Test
    fun recuperacion_muestra_loading_y_bloquea_doble_envio() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 1_000L)
        val holder = loginHolder(scope = this, auth = auth)

        holder.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        holder.onEvent(LoginEvent.ForgotPassword)
        runCurrent()
        holder.onEvent(LoginEvent.ForgotPassword)

        assertTrue(holder.state.value.isBusy)
        assertTrue(holder.state.value.passwordResetState is UiState.Loading)
        assertEquals(1, auth.passwordResetCallCount)

        advanceUntilIdle()
    }

    @Test
    fun recuperacion_error_fake() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        auth.setPasswordResetFailure(AppError.NoConnection)
        val holder = loginHolder(scope = this, auth = auth)

        holder.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        holder.onEvent(LoginEvent.ForgotPassword)
        advanceUntilIdle()

        val resetState = holder.state.value.passwordResetState
        assertTrue(resetState is UiState.Error)
        assertEquals(AppError.NoConnection, resetState.error)
        assertTrue(!holder.state.value.isBusy)
    }

    private fun loginCliente(holder: LoginStateHolder) {
        holder.onEvent(LoginEvent.EmailChanged("cliente@demo.local"))
        holder.onEvent(LoginEvent.PasswordChanged("123456"))
        holder.onEvent(LoginEvent.Submit)
    }

    private fun loginHolder(
        scope: CoroutineScope,
        auth: FakeAuthRepository = FakeAuthRepository(operationDelayMillis = 0L),
        users: FakeUserRepository = FakeUserRepository(operationDelayMillis = 0L)
    ): LoginStateHolder {
        val obtenerPerfilActual = ObtenerPerfilActualUseCase(auth, users)
        return LoginStateHolder(
            iniciarSesion = IniciarSesionUseCase(auth, users),
            enviarRecuperacionContrasena = EnviarRecuperacionContrasenaUseCase(auth),
            restaurarSesion = RestaurarSesionUseCase(auth, obtenerPerfilActual),
            cerrarSesion = CerrarSesionUseCase(auth),
            scope = scope
        )
    }

    private fun assertError(holder: LoginStateHolder, error: AppError) {
        val authState = holder.state.value.authState
        assertTrue(authState is UiState.Error)
        assertEquals(error, authState.error)
        assertTrue(holder.state.value.sessionState is SessionState.Unauthenticated)
        assertEquals("", holder.state.value.password)
    }

    private data class DemoLogin(
        val email: String,
        val role: RolUsuario,
        val module: DemoModule
    )
}
