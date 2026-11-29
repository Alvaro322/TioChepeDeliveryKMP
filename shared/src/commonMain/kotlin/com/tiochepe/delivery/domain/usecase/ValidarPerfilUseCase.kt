package com.tiochepe.delivery.domain.usecase

import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.domain.model.ErroresDireccion
import com.tiochepe.delivery.domain.model.ErroresPerfil

/** M7: celular peruano: 9 digitos y empieza con 9. Devuelve el mensaje de error o null. */
class ValidarTelefonoUseCase {
    operator fun invoke(telefono: String): String? =
        if (esValido(telefono)) null else MENSAJE_TELEFONO

    companion object {
        private val PATRON = Regex("^9[0-9]{8}$")
        const val MENSAJE_TELEFONO = "Ingresa un celular peruano de 9 dígitos que empiece con 9."

        fun esValido(telefono: String): Boolean = PATRON.matches(telefono.trim())
    }
}

/** M7: mismas reglas que firestore.rules para usuarios/{uid} (nombre 3..80, celular peruano). */
class ValidarPerfilUseCase(
    private val validarTelefono: ValidarTelefonoUseCase = ValidarTelefonoUseCase()
) {
    operator fun invoke(nombre: String, telefono: String): ErroresPerfil {
        val nombreLimpio = nombre.trim()
        return ErroresPerfil(
            nombre = when {
                nombreLimpio.length < NOMBRE_MINIMO -> MENSAJE_NOMBRE_CORTO
                nombreLimpio.length > NOMBRE_MAXIMO -> MENSAJE_NOMBRE_LARGO
                else -> null
            },
            telefono = validarTelefono(telefono)
        )
    }

    companion object {
        const val NOMBRE_MINIMO = 3
        const val NOMBRE_MAXIMO = 80
        const val MENSAJE_NOMBRE_CORTO = "El nombre debe tener al menos 3 caracteres."
        const val MENSAJE_NOMBRE_LARGO = "El nombre no puede superar los 80 caracteres."
    }
}

/** M7: mismas reglas que firestore.rules para usuarios/{uid}/direcciones/{id}. */
class ValidarDireccionUseCase {
    operator fun invoke(direccion: Direccion): ErroresDireccion {
        val alias = direccion.alias.trim()
        val texto = direccion.direccion.trim()
        val referencia = direccion.referencia.trim()
        return ErroresDireccion(
            alias = when {
                alias.isBlank() -> MENSAJE_ALIAS
                alias.length > ALIAS_MAXIMO -> MENSAJE_ALIAS_LARGO
                else -> null
            },
            direccion = when {
                texto.isBlank() -> MENSAJE_DIRECCION
                texto.length > TEXTO_MAXIMO -> MENSAJE_DIRECCION_LARGA
                else -> null
            },
            referencia = if (referencia.length > TEXTO_MAXIMO) MENSAJE_REFERENCIA_LARGA else null
        )
    }

    companion object {
        const val ALIAS_MAXIMO = 40
        const val TEXTO_MAXIMO = 300
        const val MAXIMO_DIRECCIONES = 10
        const val MENSAJE_ALIAS = "Ingresa un alias (por ejemplo: Casa)."
        const val MENSAJE_ALIAS_LARGO = "El alias no puede superar los 40 caracteres."
        const val MENSAJE_DIRECCION = "Ingresa la dirección."
        const val MENSAJE_DIRECCION_LARGA = "La dirección no puede superar los 300 caracteres."
        const val MENSAJE_REFERENCIA_LARGA = "La referencia no puede superar los 300 caracteres."
        const val MENSAJE_MAXIMO = "Puedes guardar hasta 10 direcciones."
    }
}
