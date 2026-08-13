package com.tiochepe.delivery.presentation.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tiochepe.delivery.presentation.theme.TioChepePalette

enum class LogoPlacement {
    LOGIN,
    REGISTER,
    HEADER
}

object TioChepeLogoSpec {
    const val ContentDescription = "Logo Tío Chepe Delivery"
    const val Concept = "Monograma TC con flama de brasa y trazo de entrega rápida"
    val requiredPlacements: Set<LogoPlacement> = setOf(LogoPlacement.LOGIN, LogoPlacement.REGISTER)

    fun isRequiredPlacement(placement: LogoPlacement): Boolean = placement in requiredPlacements
}

@Composable
fun TioChepeLogo(
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    showWordmark: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TioChepeLogoMark(size = size)
        if (showWordmark) {
            Text(
                text = "Tío Chepe Delivery",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TioChepePalette.Burgundy
            )
        }
    }
}

@Composable
private fun TioChepeLogoMark(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = TioChepeLogoSpec.ContentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = this.size.width
            val radius = width / 2f
            drawCircle(color = TioChepePalette.Burgundy, radius = radius)
            drawCircle(color = TioChepePalette.Golden, radius = radius * 0.86f)
            drawCircle(color = TioChepePalette.BurgundyDark, radius = radius * 0.72f)

            val flame = Path().apply {
                moveTo(width * 0.62f, width * 0.16f)
                cubicTo(width * 0.75f, width * 0.31f, width * 0.69f, width * 0.41f, width * 0.60f, width * 0.47f)
                cubicTo(width * 0.48f, width * 0.39f, width * 0.54f, width * 0.27f, width * 0.62f, width * 0.16f)
            }
            drawPath(path = flame, color = TioChepePalette.Golden)

            val innerFlame = Path().apply {
                moveTo(width * 0.64f, width * 0.28f)
                cubicTo(width * 0.70f, width * 0.37f, width * 0.64f, width * 0.43f, width * 0.58f, width * 0.45f)
                cubicTo(width * 0.56f, width * 0.38f, width * 0.60f, width * 0.33f, width * 0.64f, width * 0.28f)
            }
            drawPath(path = innerFlame, color = TioChepePalette.Orange)

            drawArc(
                color = Color.White.copy(alpha = 0.92f),
                startAngle = 18f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(width * 0.16f, width * 0.19f),
                size = Size(width * 0.68f, width * 0.68f),
                style = Stroke(width = width * 0.045f, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "TC",
            modifier = Modifier.padding(top = size * 0.05f),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
    }
}
