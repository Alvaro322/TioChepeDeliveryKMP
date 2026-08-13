package com.tiochepe.delivery.presentation.register

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeUserRepository
import com.tiochepe.delivery.domain.model.RolUsuario
import com.tiochepe.delivery.domain.usecase.RegistrarClienteUseCase
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.app.DemoModule
import com.tiochepe.delivery.presentation.session.SessionRouter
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
class RegisterStateHolderTest {
    @Test
    fun estado_inicial() = runTest {
        val holder = registerHolder(scope = this)

        assertTrue(holder.state.value.submitState is UiState.Idle)
        assertEquals("", holder.state.value.nombre)
        assertEquals("", holder.state.value.correo)
        assertEquals("", holder.state.value.telefono)
        assertEquals("", holder.state.value.password)
        assertEquals("", holder.state.value.confirmPassword)
    }

    @Test
    fun nombre_minimo() = runTest {
        val holder = registerHolder(scope = this)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.NombreChanged("Al"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertEquals("El nombre debe tener al menos 3 caracteres.", holder.state.value.nombreError)
        assertTrue(holder.state.value.submitState is UiState.Idle)
    }

    @Test
    fun correo_invalido() = runTest {
        val holder = registerHolder(scope = this)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.CorreoChanged("correo-invalido"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertTrue(holder.state.value.correoError?.contains("correo") == true)
        assertTrue(holder.state.value.submitState is UiState.Idle)
    }

    @Test
    fun telefono_peruano_requiere_9_digitos() = runTest {
        val holder = registerHolder(scope = this)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.TelefonoChanged("98765"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertTrue(holder.state.value.telefonoError?.contains("9") == true)
    }

    @Test
    fun telefono_filtra_caracteres_y_limita_9_digitos() = runTest {
        val holder = registerHolder(scope = this)

        holder.onEvent(RegisterEvent.TelefonoChanged("abc9876543210xyz"))

        assertEquals("987654321", holder.state.value.telefono)
    }

    @Test
    fun contrasena_debil() = runTest {
        val holder = registerHolder(scope = this)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.PasswordChanged("solominusculas"))
        holder.onEvent(RegisterEvent.ConfirmPasswordChanged("solominusculas"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertTrue(holder.state.value.passwordError?.contains("8") == true)
    }

    @Test
    fun confirmacion_distinta() = runTest {
        val holder = registerHolder(scope = this)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.ConfirmPasswordChanged("Cliente1234"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertTrue(holder.state.value.confirmPasswordError?.contains("coinciden") == true)
    }

    @Test
    fun registro_correcto_crea_perfil_cliente() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        val holder = registerHolder(scope = this, auth = auth, users = users)
        val effects = mutableListOf<RegisterEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effects += it }
        }

        fillValidForm(holder, correo = "Nuevo.Cliente@Demo.Local")
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        val profile = users.currentUsers().first { it.correo == "nuevo.cliente@demo.local" }
        assertTrue(holder.state.value.submitState is UiState.Success)
        assertEquals(RolUsuario.CLIENTE, profile.rol)
        assertTrue(profile.activo)
        assertEquals("Cliente Demo", profile.nombre)
        assertEquals("987654321", profile.telefono)
        assertEquals("", holder.state.value.password)
        assertEquals("", holder.state.value.confirmPassword)
        assertTrue(effects.any { it is RegisterEffect.ShowMessage })
        assertEquals(RolUsuario.CLIENTE, effects.registeredSession().rol)
        assertEquals(1, auth.registerClientCallCount)
    }

    @Test
    fun correo_ya_registrado() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val holder = registerHolder(scope = this, auth = auth)

        fillValidForm(holder, correo = "cliente@demo.local")
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        val submitState = holder.state.value.submitState
        assertTrue(submitState is UiState.Error)
        val validationError = submitState.error as? AppError.Validation
        assertTrue(validationError != null)
        assertTrue(validationError.message.contains("registrado"))
        assertEquals(1, auth.registerClientCallCount)
    }

    @Test
    fun loading_bloquea_segundo_envio() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 1_000L)
        val users = FakeUserRepository(operationDelayMillis = 1_000L)
        val holder = registerHolder(scope = this, auth = auth, users = users)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.Submit)
        runCurrent()
        holder.onEvent(RegisterEvent.Submit)

        assertTrue(holder.state.value.isBusy)
        assertTrue(holder.state.value.submitState is UiState.Loading)
        assertEquals(1, auth.registerClientCallCount)

        advanceUntilIdle()
    }

    @Test
    fun error_simulado_de_auth_limpia_contrasenas() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        auth.setRegisterFailure(AppError.NoConnection)
        val holder = registerHolder(scope = this, auth = auth)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        val submitState = holder.state.value.submitState
        assertTrue(submitState is UiState.Error)
        assertEquals(AppError.NoConnection, submitState.error)
        assertEquals("", holder.state.value.password)
        assertEquals("", holder.state.value.confirmPassword)
    }

    @Test
    fun error_simulado_de_perfil_no_expone_detalles_tecnicos() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L, createFailure = AppError.PermissionDenied)
        val holder = registerHolder(scope = this, auth = auth, users = users)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        val submitState = holder.state.value.submitState
        assertTrue(submitState is UiState.Error)
        assertEquals(AppError.PermissionDenied, submitState.error)
        assertEquals(1, auth.signOutCallCount)
        assertNull(auth.currentUserId.value)
        assertEquals("", holder.state.value.password)
        assertEquals("", holder.state.value.confirmPassword)
    }

    @Test
    fun registro_asigna_rol_cliente_automaticamente() = runTest {
        val users = FakeUserRepository(operationDelayMillis = 0L)
        val holder = registerHolder(scope = this, users = users)

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertTrue(users.currentUsers().any { it.correo == "registro.nuevo@demo.local" && it.rol == RolUsuario.CLIENTE && it.activo })
    }

    @Test
    fun registro_navega_al_modulo_cliente() = runTest {
        val holder = registerHolder(scope = this)
        val effects = mutableListOf<RegisterEffect>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            holder.effects.collect { effects += it }
        }

        fillValidForm(holder)
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()

        assertEquals(DemoModule.CLIENTE, SessionRouter.moduleFor(effects.registeredSession().rol))
    }

    @Test
    fun reset_limpia_estado() = runTest {
        val holder = registerHolder(scope = this)

        holder.onEvent(RegisterEvent.NombreChanged("Al"))
        holder.onEvent(RegisterEvent.Submit)
        advanceUntilIdle()
        holder.onEvent(RegisterEvent.Reset)

        assertTrue(holder.state.value.submitState is UiState.Idle)
        assertEquals("", holder.state.value.nombre)
        assertNull(holder.state.value.nombreError)
    }

    private fun fillValidForm(
        holder: RegisterStateHolder,
        correo: String = "registro.nuevo@demo.local"
    ) {
        holder.onEvent(RegisterEvent.NombreChanged("Cliente Demo"))
        holder.onEvent(RegisterEvent.CorreoChanged(correo))
        holder.onEvent(RegisterEvent.TelefonoChanged("987654321"))
        holder.onEvent(RegisterEvent.PasswordChanged("Cliente123"))
        holder.onEvent(RegisterEvent.ConfirmPasswordChanged("Cliente123"))
    }

    private fun registerHolder(
        scope: CoroutineScope,
        auth: FakeAuthRepository = FakeAuthRepository(operationDelayMillis = 0L),
        users: FakeUserRepository = FakeUserRepository(operationDelayMillis = 0L)
    ): RegisterStateHolder {
        return RegisterStateHolder(
            registrarCliente = RegistrarClienteUseCase(auth, users),
            scope = scope
        )
    }

    private fun List<RegisterEffect>.registeredSession() =
        filterIsInstance<RegisterEffect.Registered>().single().session
}
