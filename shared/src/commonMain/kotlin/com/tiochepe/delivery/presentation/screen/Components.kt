package com.tiochepe.delivery.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.domain.model.EstadoPedido
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TioChepePalette.Golden,
            contentColor = TioChepePalette.Text,
            disabledContainerColor = TioChepePalette.GoldenSoft,
            disabledContentColor = TioChepePalette.MutedText
        )
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun PrimaryActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    PrimaryButton(text = text, onClick = onClick, modifier = modifier, enabled = enabled)
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, TioChepePalette.Burgundy),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TioChepePalette.Burgundy)
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = TioChepePalette.Danger,
            contentColor = Color.White
        )
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TioChepePalette.MutedText)
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(TioChepePalette.Golden, shape = CircleShape)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = TioChepePalette.MutedText)
                Text(
                    value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = TioChepePalette.Burgundy
                )
            }
        }
    }
}

@Composable
fun StatusBadge(status: EstadoPedido, modifier: Modifier = Modifier) {
    val colors = status.statusColors()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = colors.background,
        contentColor = colors.content
    ) {
        Text(
            text = status.statusLabel(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SectionTabs(
    options: List<Pair<String, String>>,
    selectedKey: String,
    onSelected: (String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (key, label) ->
            if (key == selectedKey) {
                PrimaryButton(
                    text = label,
                    onClick = { onSelected(key) },
                    modifier = Modifier.weight(1f)
                )
            } else {
                SecondaryButton(
                    text = label,
                    onClick = { onSelected(key) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun <T> BoundedLazyList(
    items: List<T>,
    modifier: Modifier = Modifier,
    itemContent: @Composable (T) -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 560.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items) { item ->
            itemContent(item)
        }
    }
}

@Composable
fun TimelineDot(active: Boolean) {
    val color = if (active) TioChepePalette.Burgundy else TioChepePalette.GoldenSoft
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color = color, shape = CircleShape)
    )
}

private data class BadgeColors(val background: Color, val content: Color)

private fun EstadoPedido.statusColors(): BadgeColors = when (this) {
    EstadoPedido.RECIBIDO -> BadgeColors(TioChepePalette.GoldenSoft, TioChepePalette.Text)
    EstadoPedido.CONFIRMADO -> BadgeColors(TioChepePalette.Info.copy(alpha = 0.14f), TioChepePalette.Info)
    EstadoPedido.EN_PREPARACION -> BadgeColors(TioChepePalette.Orange.copy(alpha = 0.16f), TioChepePalette.Orange)
    EstadoPedido.LISTO_ENTREGA -> BadgeColors(TioChepePalette.Success.copy(alpha = 0.14f), TioChepePalette.Success)
    EstadoPedido.EN_CAMINO -> BadgeColors(TioChepePalette.Burgundy.copy(alpha = 0.12f), TioChepePalette.Burgundy)
    EstadoPedido.ENTREGADO -> BadgeColors(TioChepePalette.Success.copy(alpha = 0.18f), TioChepePalette.Success)
    EstadoPedido.CANCELADO -> BadgeColors(TioChepePalette.Danger.copy(alpha = 0.12f), TioChepePalette.Danger)
}

private fun EstadoPedido.statusLabel(): String = when (this) {
    EstadoPedido.RECIBIDO -> "Recibido"
    EstadoPedido.CONFIRMADO -> "Confirmado"
    EstadoPedido.EN_PREPARACION -> "En preparaci\u00F3n"
    EstadoPedido.LISTO_ENTREGA -> "Listo para entrega"
    EstadoPedido.EN_CAMINO -> "En camino"
    EstadoPedido.ENTREGADO -> "Entregado"
    EstadoPedido.CANCELADO -> "Cancelado"
}
