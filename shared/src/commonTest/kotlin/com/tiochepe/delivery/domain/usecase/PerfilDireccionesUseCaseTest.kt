package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.core.AppError
import com.tiochepe.delivery.core.AppResult
import com.tiochepe.delivery.data.fake.FakeAuthRepository
import com.tiochepe.delivery.data.fake.FakeDireccionRepository
import com.tiochepe.delivery.data.fake.FakeUserRepository
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.model.RolUsuario
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** M7: registro interrumpido, perfil del cliente, direcciones guardadas y celular peruano. */
class PerfilDireccionesUseCaseTest {

    // ---- Telefono peruano ----

    @Test
    fun telefono_valido_tiene_9_digitos_y_empieza_con_9() {
        val validar = ValidarTelefonoUseCase()
        assertNull(validar("987654321"))
        assertNull(validar(" 912345678 "))
    }

    @Test
    fun telefono_invalido_si_no_empieza_con_9_o_no_tiene_9_digitos() {
        val validar = ValidarTelefonoUseCase()
        listOf("812345678", "98765432", "9876543210", "98765432a", "", "064123456").forEach { telefono ->
            assertEquals(ValidarTelefonoUseCase.MENSAJE_TELEFONO, validar(telefono), "Deberia rechazar: $telefono")
        }
    }

    @Test
    fun validar_perfil_exige_nombre_de_3_a_80_caracteres() {
        val validar = ValidarPerfilUseCase()
        assertEquals(ValidarPerfilUseCase.MENSAJE_NOMBRE_CORTO, validar("Al", "987654321").nombre)
        assertEquals(ValidarPerfilUseCase.MENSAJE_NOMBRE_LARGO, validar("a".repeat(81), "987654321").nombre)
        assertTrue(validar("Ana Torres", "987654321").esValido)
    }

    // ---- Completar perfil (registro interrumpido) ----

    @Test
    fun iniciar_sesion_sin_perfil_no_cierra_la_sesion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)

        val result = IniciarSesionUseCase(auth, users)("incompleto@demo.local", "123456")

        assertEquals(AppError.MissingProfile, (result as AppResult.Failure).error)
        assertEquals(0, auth.signOutCallCount)
        assertEquals("cliente-incompleto", auth.currentUserId.value)
    }

    @Test
    fun iniciar_sesion_con_otro_error_de_perfil_si_cierra_la_sesion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        users.setUserFailure("cliente-demo", AppError.InvalidRole)

        IniciarSesionUseCase(auth, users)("cliente@demo.local", "123456")

        assertEquals(1, auth.signOutCallCount)
    }

    @Test
    fun completar_perfil_crea_cliente_con_correo_de_la_cuenta() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        auth.signIn("incompleto@demo.local", "123456")

        val result = CompletarPerfilUseCase(auth, users)(" Rosa Quispe ", "987654321")

        val session = (result as AppResult.Success).data
        assertEquals("cliente-incompleto", session.userId)
        assertEquals("Rosa Quispe", session.nombre)
        assertEquals("incompleto@demo.local", session.correo)
        assertEquals(RolUsuario.CLIENTE, session.rol)
        val creado = users.currentUsers().single { it.id == "cliente-incompleto" }
        assertEquals("987654321", creado.telefono)
        assertTrue(creado.activo)
    }

    @Test
    fun completar_perfil_valida_telefono_y_no_crea_documento() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)
        auth.signIn("incompleto@demo.local", "123456")

        val result = CompletarPerfilUseCase(auth, users)("Rosa Quispe", "812345678")

        assertEquals(AppError.Validation(ValidarTelefonoUseCase.MENSAJE_TELEFONO), (result as AppResult.Failure).error)
        assertTrue(users.currentUsers().none { it.id == "cliente-incompleto" })
        assertEquals(0, auth.signOutCallCount)
    }

    @Test
    fun completar_perfil_sin_sesion_falla() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val result = CompletarPerfilUseCase(auth, FakeUserRepository(operationDelayMillis = 0L))("Rosa Quispe", "987654321")
        assertEquals(AppError.SessionExpired, (result as AppResult.Failure).error)
    }

    @Test
    fun completar_perfil_si_falla_la_escritura_conserva_la_sesion() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L, createFailure = AppError.PermissionDenied)
        auth.signIn("incompleto@demo.local", "123456")

        val result = CompletarPerfilUseCase(auth, users)("Rosa Quispe", "987654321")

        assertEquals(AppError.PermissionDenied, (result as AppResult.Failure).error)
        assertEquals("cliente-incompleto", auth.currentUserId.value)
    }

    // ---- Actualizar perfil ----

    @Test
    fun actualizar_perfil_cambia_nombre_y_telefono_del_usuario_actual() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)

        val result = ActualizarPerfilUseCase(auth, users)("  Cliente Nuevo ", "912345678")

        assertEquals(PerfilActualizado("Cliente Nuevo", "912345678"), (result as AppResult.Success).data)
        val usuario = users.currentUsers().single { it.id == "cliente-demo" }
        assertEquals("Cliente Nuevo", usuario.nombre)
        assertEquals("912345678", usuario.telefono)
        assertEquals("cliente@demo.local", usuario.correo)
        assertEquals(RolUsuario.CLIENTE, usuario.rol)
    }

    @Test
    fun actualizar_perfil_rechaza_datos_invalidos_sin_escribir() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val users = FakeUserRepository(operationDelayMillis = 0L)

        val result = ActualizarPerfilUseCase(auth, users)("Cliente Demo", "123")

        assertTrue((result as AppResult.Failure).error is AppError.Validation)
        assertEquals("999888777", users.currentUsers().single { it.id == "cliente-demo" }.telefono)
    }

    @Test
    fun actualizar_perfil_sin_sesion_falla() = runTest {
        val auth = FakeAuthRepository(operationDelayMillis = 0L)
        val result = ActualizarPerfilUseCase(auth, FakeUserRepository(operationDelayMillis = 0L))("Cliente Demo", "987654321")
        assertEquals(AppError.SessionExpired, (result as AppResult.Failure).error)
    }

    // ---- Direcciones ----

    @Test
    fun consultar_direcciones_solo_devuelve_las_del_usuario_actual_ordenadas() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(
            initial = mapOf(
                "cliente-demo" to listOf(Direccion("t", "Trabajo", "Jr. Real 1"), Direccion("c", "Casa", "Av. Uno 2")),
                "otro-cliente" to listOf(Direccion("x", "Ajena", "No debe verse"))
            ),
            operationDelayMillis = 0L
        )

        val result = ConsultarDireccionesUseCase(auth, repo)()

        assertEquals(listOf("Casa", "Trabajo"), (result as AppResult.Success).data.map { it.alias })
    }

    @Test
    fun consultar_direcciones_sin_sesion_falla() = runTest {
        val result = ConsultarDireccionesUseCase(FakeAuthRepository(operationDelayMillis = 0L), FakeDireccionRepository(operationDelayMillis = 0L))()
        assertEquals(AppError.SessionExpired, (result as AppResult.Failure).error)
    }

    @Test
    fun guardar_direccion_nueva_asigna_id_y_limpia_espacios() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(initial = emptyMap(), operationDelayMillis = 0L)

        val result = GuardarDireccionUseCase(auth, repo)(Direccion("", "  Casa ", " Av. Los Pinos 123 ", " Portón verde "))

        val guardada = (result as AppResult.Success).data
        assertTrue(guardada.id.isNotBlank())
        assertEquals(Direccion(guardada.id, "Casa", "Av. Los Pinos 123", "Portón verde"), repo.direccionesDe("cliente-demo").single())
    }

    @Test
    fun guardar_direccion_existente_la_reemplaza() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val original = Direccion("casa", "Casa", "Av. Uno 1")
        val repo = FakeDireccionRepository(initial = mapOf("cliente-demo" to listOf(original)), operationDelayMillis = 0L)

        GuardarDireccionUseCase(auth, repo)(original.copy(direccion = "Av. Dos 2"), existentes = listOf(original))

        assertEquals("Av. Dos 2", repo.direccionesDe("cliente-demo").single().direccion)
    }

    @Test
    fun guardar_direccion_valida_campos_obligatorios() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(initial = emptyMap(), operationDelayMillis = 0L)
        val guardar = GuardarDireccionUseCase(auth, repo)

        val sinAlias = guardar(Direccion("", " ", "Av. Uno 1"))
        val sinDireccion = guardar(Direccion("", "Casa", " "))
        val aliasLargo = guardar(Direccion("", "a".repeat(41), "Av. Uno 1"))

        assertEquals(AppError.Validation(ValidarDireccionUseCase.MENSAJE_ALIAS), (sinAlias as AppResult.Failure).error)
        assertEquals(AppError.Validation(ValidarDireccionUseCase.MENSAJE_DIRECCION), (sinDireccion as AppResult.Failure).error)
        assertEquals(AppError.Validation(ValidarDireccionUseCase.MENSAJE_ALIAS_LARGO), (aliasLargo as AppResult.Failure).error)
        assertTrue(repo.direccionesDe("cliente-demo").isEmpty())
    }

    @Test
    fun guardar_direccion_rechaza_alias_repetido_y_maximo() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(initial = emptyMap(), operationDelayMillis = 0L)
        val guardar = GuardarDireccionUseCase(auth, repo)
        val casa = Direccion("casa", "Casa", "Av. Uno 1")

        val repetido = guardar(Direccion("", "casa", "Otra"), existentes = listOf(casa))
        val diez = (1..10).map { Direccion("d$it", "Alias $it", "Calle $it") }
        val excedido = guardar(Direccion("", "Nueva", "Calle 11"), existentes = diez)

        assertEquals(AppError.Validation(GuardarDireccionUseCase.MENSAJE_ALIAS_REPETIDO), (repetido as AppResult.Failure).error)
        assertEquals(AppError.Validation(ValidarDireccionUseCase.MENSAJE_MAXIMO), (excedido as AppResult.Failure).error)
    }

    @Test
    fun eliminar_direccion_solo_borra_la_del_usuario_actual() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(
            initial = mapOf(
                "cliente-demo" to listOf(Direccion("casa", "Casa", "Av. Uno 1")),
                "otro-cliente" to listOf(Direccion("ajena", "Ajena", "Calle 9"))
            ),
            operationDelayMillis = 0L
        )
        val eliminar = EliminarDireccionUseCase(auth, repo)

        assertTrue(eliminar("casa") is AppResult.Success)
        assertTrue(eliminar("ajena") is AppResult.Failure)
        assertTrue(repo.direccionesDe("cliente-demo").isEmpty())
        assertEquals(1, repo.direccionesDe("otro-cliente").size)
    }

    @Test
    fun repositorio_fake_propaga_fallos() = runTest {
        val auth = FakeAuthRepository(initialUserId = "cliente-demo", operationDelayMillis = 0L)
        val repo = FakeDireccionRepository(operationDelayMillis = 0L, failure = AppError.NoConnection)

        val result = ConsultarDireccionesUseCase(auth, repo)()

        assertEquals(AppError.NoConnection, (result as AppResult.Failure).error)
        assertFalse(repo.direccionesDe("cliente-demo").isEmpty())
    }
}
