package com.tiochepe.delivery.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.core.toUserMessage
import com.tiochepe.delivery.presentation.UiState
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun <T> StateContent(
    state: UiState<T>,
    emptyMessage: String,
    onRetry: () -> Unit,
    content: @Composable (T) -> Unit
) {
    when (state) {
        UiState.Idle -> EmptyStateView("Toca actualizar para cargar informaci\u00F3n.")
        UiState.Loading -> LoadingView()
        UiState.Empty -> EmptyStateView(emptyMessage)
        is UiState.Error -> ErrorView(
            message = state.error.toUserMessage(),
            canRetry = state.canRetry,
            onRetry = onRetry
        )
        is UiState.Success -> content(state.data)
    }
}

@Composable
fun LoadingView(message: String = "Cargando informaci\u00F3n...") {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(modifier = Modifier.size(34.dp), color = TioChepePalette.Burgundy)
            Text(message, style = MaterialTheme.typography.bodyMedium, color = TioChepePalette.MutedText)
        }
    }
}

@Composable
fun EmptyStateView(message: String) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("\uD83D\uDCE6", style = MaterialTheme.typography.headlineSmall)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sin datos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = TioChepePalette.MutedText)
            }
        }
    }
}

@Composable
fun ErrorView(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("\u26A0", style = MaterialTheme.typography.titleLarge)
                Text("No se pudo cargar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            if (canRetry) {
                PrimaryButton(text = "Reintentar", onClick = onRetry)
            }
        }
    }
}
