package com.tiochepe.delivery.presentation.login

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
import androidx.compose.material3.TextButton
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
fun LoginScreen(
    state: LoginScreenState,
    onEvent: (LoginEvent) -> Unit,
    onRegisterRequested: () -> Unit = {}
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
                LoginBrandHeader()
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
                            text = "Iniciar sesi\u00F3n",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = TioChepePalette.Burgundy
                        )
                        Text(
                            text = "Accede a tu m\u00F3dulo de trabajo o al seguimiento de tus pedidos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TioChepePalette.MutedText
                        )
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = state.email,
                            enabled = !state.isBusy,
                            singleLine = true,
                            onValueChange = { onEvent(LoginEvent.EmailChanged(it)) },
                            label = { Text("Correo") },
                            isError = state.emailError != null,
                            supportingText = { state.emailError?.let { Text(it) } },
                            shape = RoundedCornerShape(8.dp)
                        )
                        OutlinedTextField(
                            modifier = Modifier.fillMaxWidth(),
                            value = state.password,
                            enabled = !state.isBusy,
                            singleLine = true,
                            onValueChange = { onEvent(LoginEvent.PasswordChanged(it)) },
                            label = { Text("Contrase\u00F1a") },
                            visualTransformation = PasswordVisualTransformation(),
                            isError = state.passwordError != null,
                            supportingText = { state.passwordError?.let { Text(it) } },
                            shape = RoundedCornerShape(8.dp)
                        )
                        TextButton(
                            enabled = !state.isBusy,
                            onClick = { onEvent(LoginEvent.ForgotPassword) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("\u00BFOlvidaste tu contrase\u00F1a?", color = TioChepePalette.Burgundy)
                        }
                        PrimaryButton(
                            enabled = !state.isBusy,
                            onClick = { onEvent(LoginEvent.Submit) },
                            modifier = Modifier.fillMaxWidth(),
                            text = "Iniciar sesi\u00F3n"
                        )
                        SecondaryButton(
                            enabled = !state.isBusy,
                            onClick = onRegisterRequested,
                            modifier = Modifier.fillMaxWidth(),
                            text = "Crear cuenta de cliente"
                        )
                        LoginStatus(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginBrandHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TioChepeLogo(size = 96.dp)
        Text(
            text = "T\u00EDo Chepe Delivery",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
        Text(
            text = "Pedidos calientes, roles claros y seguimiento ordenado.",
            style = MaterialTheme.typography.bodyMedium,
            color = TioChepePalette.GoldenSoft
        )
    }
}

@Composable
private fun LoginStatus(state: LoginScreenState) {
    when {
        state.authState is UiState.Loading -> InlineProgress("Validando sesi\u00F3n...")
        state.passwordResetState is UiState.Loading -> InlineProgress("Enviando correo de recuperaci\u00F3n...")
        state.passwordResetState is UiState.Success -> StatusText(
            "Si el correo est\u00E1 registrado, recibir\u00E1s un enlace para restablecer tu contrase\u00F1a."
        )
        state.passwordResetState is UiState.Error -> StatusText(
            state.passwordResetState.error.toUserMessage(),
            isError = true
        )
        state.authState is UiState.Error -> StatusText(
            state.authState.error.toUserMessage(),
            isError = true
        )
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
