package com.tiochepe.delivery.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.common.ProductoUi
import com.tiochepe.delivery.presentation.theme.TioChepePalette

@Composable
fun ProductCard(
    product: ProductoUi,
    modifier: Modifier = Modifier,
    actionText: String? = "Agregar",
    enabled: Boolean = true,
    onAction: (() -> Unit)? = null
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = TioChepePalette.Card),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ProductIcon(product)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CategoryBadge(product.categoria)
                    Text(product.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(product.descripcion, style = MaterialTheme.typography.bodyMedium, color = TioChepePalette.MutedText)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    product.precioTexto,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TioChepePalette.Burgundy,
                    fontWeight = FontWeight.Bold
                )
                if (!product.disponible) {
                    Text("Agotado", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
                }
            }
            if (actionText != null && onAction != null) {
                PrimaryButton(
                    text = actionText,
                    enabled = enabled && product.disponible,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ProductIcon(product: ProductoUi) {
    Surface(
        modifier = Modifier.size(64.dp),
        shape = RoundedCornerShape(8.dp),
        color = TioChepePalette.GoldenSoft
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(product.iconText(), style = MaterialTheme.typography.headlineLarge)
        }
    }
}

@Composable
private fun CategoryBadge(category: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = TioChepePalette.Burgundy.copy(alpha = 0.10f),
        contentColor = TioChepePalette.Burgundy
    ) {
        Text(
            text = category.ifBlank { "Especial" },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun ProductoUi.iconText(): String {
    val category = categoria.lowercase()
    val name = nombre.lowercase()
    return when {
        category.contains("bebida") || name.contains("gaseosa") -> "\uD83E\uDD64"
        category.contains("pollo") || name.contains("pollo a la brasa") || name.contains("pollo entero") -> "\uD83C\uDF57"
        else -> "\uD83C\uDF5F"
    }
}
