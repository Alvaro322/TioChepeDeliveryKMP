package com.tiochepe.delivery.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun ModuleLayout(
    title: String,
    message: String?,
    onBack: (() -> Unit)?,
    onRefresh: () -> Unit,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    AppScaffold(
        title = title,
        message = message,
        onBack = onBack,
        onRefresh = onRefresh,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onSignOut = onSignOut,
        content = content
    )
}

@Composable
fun AppScaffold(
    title: String,
    message: String?,
    onBack: (() -> Unit)?,
    onRefresh: () -> Unit,
    sessionName: String? = null,
    sessionRole: String? = null,
    onSignOut: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(modifier = Modifier.fillMaxSize(), color = TioChepePalette.Background) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppHeader(
                title = title,
                sessionName = sessionName,
                sessionRole = sessionRole,
                onBack = onBack,
                onRefresh = onRefresh,
                onSignOut = onSignOut
            )
            if (message != null) {
                MessageBanner(message)
            }
            content()
        }
    }
}

@Composable
fun AppHeader(
    title: String,
    sessionName: String?,
    sessionRole: String?,
    onBack: (() -> Unit)?,
    onRefresh: () -> Unit,
    onSignOut: (() -> Unit)?
) {
    RoleHeader(
        title = title,
        sessionName = sessionName,
        sessionRole = sessionRole,
        onBack = onBack,
        onRefresh = onRefresh,
        onSignOut = onSignOut
    )
}

@Composable
fun RoleHeader(
    title: String,
    sessionName: String?,
    sessionRole: String?,
    onBack: (() -> Unit)?,
    onRefresh: () -> Unit,
    onSignOut: (() -> Unit)?
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.BurgundyDark),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            TioChepePalette.BurgundyDark,
                            TioChepePalette.Burgundy,
                            TioChepePalette.Orange
                        )
                    )
                )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TioChepeLogo(size = 48.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = if (sessionName != null && sessionRole != null) {
                                "$sessionName \u00B7 $sessionRole"
                            } else {
                                "Sesi\u00F3n activa"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TioChepePalette.GoldenSoft
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (onBack != null) {
                        HeaderButton(text = "Volver", onClick = onBack, modifier = Modifier.weight(1f))
                    }
                    HeaderButton(text = "Actualizar", onClick = onRefresh, modifier = Modifier.weight(1f))
                    if (onSignOut != null) {
                        HeaderButton(text = "Cerrar sesi\u00F3n", onClick = onSignOut, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, TioChepePalette.GoldenSoft)
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MessageBanner(message: String) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.GoldenSoft)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("\u26A1", style = MaterialTheme.typography.titleMedium)
            Text(
                text = message,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = TioChepePalette.Text
            )
        }
    }
}
