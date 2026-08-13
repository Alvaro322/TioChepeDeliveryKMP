package com.tiochepe.delivery.presentation.register

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.screen.PrimaryButton
import com.tiochepe.delivery.presentation.screen.SecondaryButton
import com.tiochepe.delivery.presentation.screen.TioChepeLogo
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun RegisterScreen(
    state: RegisterState,
    onEvent: (RegisterEvent) -> Unit,
    onBackToLogin: () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = TioChepePalette.Background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            TioChepePalette.BurgundyDark,
                            TioChepePalette.Burgundy,
                            TioChepePalette.Background
                        )
                    )
                )
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                RegisterBrandHeader()
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Surface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Registro de cliente",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = TioChepePalette.Burgundy
                        )
                        Text(
                            text = "Crea tu cuenta para pedir, pagar al recibir y revisar el avance.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TioChepePalette.MutedText
                        )
                        RegisterFields(state = state, onEvent = onEvent)
                        PrimaryButton(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy,
                            onClick = { onEvent(RegisterEvent.Submit) },
                            text = "Crear cuenta"
                        )
                        SecondaryButton(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.isBusy,
                            onClick = onBackToLogin,
                            text = "Volver a iniciar sesi\u00F3n"
                        )
                        RegisterStatus(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun RegisterBrandHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TioChepeLogo(size = 88.dp)
        Text(
            text = "T\u00EDo Chepe Delivery",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
        Text(
            text = "Tu cuenta de cliente para ordenar sin vueltas.",
            style = MaterialTheme.typography.bodyMedium,
            color = TioChepePalette.GoldenSoft
        )
    }
}

@Composable
private fun RegisterFields(
    state: RegisterState,
    onEvent: (RegisterEvent) -> Unit
) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = state.nombre,
        enabled = !state.isBusy,
        singleLine = true,
        onValueChange = { onEvent(RegisterEvent.NombreChanged(it)) },
        label = { Text("Nombre") },
        isError = state.nombreError != null,
        supportingText = { state.nombreError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = state.correo,
        enabled = !state.isBusy,
        singleLine = true,
        onValueChange = { onEvent(RegisterEvent.CorreoChanged(it)) },
        label = { Text("Correo") },
        isError = state.correoError != null,
        supportingText = { state.correoError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = state.telefono,
        enabled = !state.isBusy,
        singleLine = true,
        onValueChange = { onEvent(RegisterEvent.TelefonoChanged(it)) },
        label = { Text("Tel\u00E9fono") },
        isError = state.telefonoError != null,
        supportingText = { state.telefonoError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = state.password,
        enabled = !state.isBusy,
        singleLine = true,
        onValueChange = { onEvent(RegisterEvent.PasswordChanged(it)) },
        label = { Text("Contrase\u00F1a") },
        visualTransformation = PasswordVisualTransformation(),
        isError = state.passwordError != null,
        supportingText = { state.passwordError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = state.confirmPassword,
        enabled = !state.isBusy,
        singleLine = true,
        onValueChange = { onEvent(RegisterEvent.ConfirmPasswordChanged(it)) },
        label = { Text("Confirmaci\u00F3n") },
        visualTransformation = PasswordVisualTransformation(),
        isError = state.confirmPasswordError != null,
        supportingText = { state.confirmPasswordError?.let { Text(it) } },
        shape = RoundedCornerShape(8.dp)
    )
}

@Composable
private fun RegisterStatus(state: RegisterState) {
    when (state.submitState) {
        is UiState.Loading -> InlineProgress("Registrando cliente...")
        is UiState.Success -> StatusText("Cliente registrado correctamente.")
        is UiState.Error -> StatusText(state.submitState.error.toUserMessage(), isError = true)
        else -> Unit
    }
}

@Composable
private fun InlineProgress(message: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CircularProgressIndicator(color = TioChepePalette.Burgundy)
        Text(message, color = TioChepePalette.MutedText)
    }
}

@Composable
private fun StatusText(message: String, isError: Boolean = false) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = if (isError) MaterialTheme.colorScheme.error else TioChepePalette.Success
    )
}
