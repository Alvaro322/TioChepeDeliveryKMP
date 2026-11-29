package com.tiochepe.delivery.presentation.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.Direccion
import com.tiochepe.delivery.presentation.screen.BoundedLazyList
import com.tiochepe.delivery.presentation.screen.DangerButton
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.SecondaryButton
import com.tiochepe.delivery.presentation.screen.SectionTitle
import com.tiochepe.delivery.presentation.screen.StateContent
import com.tiochepe.delivery.presentation.screen.TioChepeLogo
import com.tiochepe.delivery.presentation.theme.TioChepePalette

/** M7: se muestra tras el login cuando la cuenta Auth no tiene documento en usuarios. */
@Composable
fun CompletarPerfilScreen(
    state: CompletarPerfilState,
    message: String?,
    onEvent: (CompletarPerfilEvent) -> Unit,
    onCancel: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = TioChepePalette.Background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(TioChepePalette.BurgundyDark, TioChepePalette.Burgundy, TioChepePalette.Background)
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TioChepeLogo(size = 88.dp)
                Text(
                    text = "Completa tu perfil",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Surface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Tu cuenta ya existe, pero el registro no terminó. Ingresa tus datos para continuar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TioChepePalette.MutedText
                        )
                        if (state.correo.isNotBlank()) {
                            Text("Correo: ${state.correo}", fontWeight = FontWeight.SemiBold)
                        }
                        NombreTelefonoFields(
                            nombre = state.nombre,
                            telefono = state.telefono,
                            nombreError = state.nombreError,
                            telefonoError = state.telefonoError,
                            enabled = !state.isBusy,
                            onNombre = { onEvent(CompletarPerfilEvent.NombreChanged(it)) },
                            onTelefono = { onEvent(CompletarPerfilEvent.TelefonoChanged(it)) }
                        )
                        PrimaryButton(
                            text = if (state.isBusy) "Guardando..." else "Guardar y continuar",
                            enabled = !state.isBusy,
                            onClick = { onEvent(CompletarPerfilEvent.Guardar) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryButton(
                            text = "Cancelar y cerrar sesión",
                            enabled = !state.isBusy,
                            onClick = onCancel,
                            modifier = Modifier.fillMaxWidth()
                        )
                        (state.errorMessage ?: message)?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

/** M7: seccion "Mi perfil" dentro del modulo cliente. */
@Composable
fun PerfilSection(
    state: PerfilState,
    onEvent: (PerfilEvent) -> Unit
) {
    SectionTitle(title = "Mi perfil", subtitle = "Tus datos se usan para contactarte al entregar el pedido.")
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.correo.isNotBlank()) {
                Text("Correo: ${state.correo}", color = TioChepePalette.MutedText)
            }
            NombreTelefonoFields(
                nombre = state.nombre,
                telefono = state.telefono,
                nombreError = state.nombreError,
                telefonoError = state.telefonoError,
                enabled = !state.isBusy,
                onNombre = { onEvent(PerfilEvent.NombreChanged(it)) },
                onTelefono = { onEvent(PerfilEvent.TelefonoChanged(it)) }
            )
            PrimaryButton(
                text = if (state.guardandoPerfil) "Guardando..." else "Guardar datos",
                enabled = !state.isBusy,
                onClick = { onEvent(PerfilEvent.GuardarPerfil) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    SectionTitle(title = "Direcciones guardadas", subtitle = "Elige una al confirmar tu pedido.")
    StateContent(
        state = state.direccionesState,
        emptyMessage = "Todavía no tienes direcciones guardadas.",
        onRetry = { onEvent(PerfilEvent.ReintentarDirecciones) }
    ) { direcciones ->
        BoundedLazyList(items = direcciones) { direccion ->
            DireccionCard(direccion = direccion, enabled = !state.isBusy, onEvent = onEvent)
        }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (state.editandoDireccionId == null) "Nueva dirección" else "Editar dirección",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = state.alias,
                enabled = !state.isBusy,
                singleLine = true,
                onValueChange = { onEvent(PerfilEvent.AliasChanged(it)) },
                label = { Text("Alias (Casa, Trabajo...)") },
                isError = state.aliasError != null,
                supportingText = { state.aliasError?.let { Text(it) } },
                shape = RoundedCornerShape(8.dp)
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = state.direccion,
                enabled = !state.isBusy,
                singleLine = true,
                onValueChange = { onEvent(PerfilEvent.DireccionChanged(it)) },
                label = { Text("Dirección") },
                isError = state.direccionError != null,
                supportingText = { state.direccionError?.let { Text(it) } },
                shape = RoundedCornerShape(8.dp)
            )
            OutlinedTextField(
                modifier = Modifier.fillMaxWidth(),
                value = state.referencia,
                enabled = !state.isBusy,
                singleLine = true,
                onValueChange = { onEvent(PerfilEvent.ReferenciaChanged(it)) },
                label = { Text("Referencia opcional") },
                isError = state.referenciaError != null,
                supportingText = { state.referenciaError?.let { Text(it) } },
                shape = RoundedCornerShape(8.dp)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    text = if (state.guardandoDireccion) "Guardando..." else "Guardar dirección",
                    enabled = !state.isBusy,
                    onClick = { onEvent(PerfilEvent.GuardarDireccion) },
                    modifier = Modifier.weight(1f)
                )
                if (state.editandoDireccionId != null) {
                    SecondaryButton(
                        text = "Cancelar",
                        enabled = !state.isBusy,
                        onClick = { onEvent(PerfilEvent.CancelarEdicion) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DireccionCard(
    direccion: Direccion,
    enabled: Boolean,
    onEvent: (PerfilEvent) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(direccion.alias, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(direccion.direccion)
            if (direccion.referencia.isNotBlank()) {
                Text("Ref.: ${direccion.referencia}", color = TioChepePalette.MutedText)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(
                    text = "Editar",
                    enabled = enabled,
                    onClick = { onEvent(PerfilEvent.EditarDireccion(direccion.id)) },
                    modifier = Modifier.weight(1f)
                )
                DangerButton(
                    text = "Eliminar",
                    enabled = enabled,
                    onClick = { onEvent(PerfilEvent.EliminarDireccion(direccion.id)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NombreTelefonoFields(
    nombre: String,
    telefono: String,
    nombreError: String?,
    telefonoError: String?,
    enabled: Boolean,
    onNombre: (String) -> Unit,
    onTelefono: (String) -> Unit
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = nombre,
        enabled = enabled,
        singleLine = true,
        onValueChange = onNombre,
        label = { Text("Nombre") },
        isError = nombreError != null,
        supportingText = { nombreError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = telefono,
        enabled = enabled,
        singleLine = true,
        onValueChange = onTelefono,
        label = { Text("Celular (9 dígitos, empieza con 9)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        isError = telefonoError != null,
        supportingText = { telefonoError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
}
