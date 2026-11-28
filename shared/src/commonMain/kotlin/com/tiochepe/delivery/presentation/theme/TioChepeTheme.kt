package com.tiochepe.delivery.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object TioChepePalette {
    val Burgundy = Color(0xFF7B1E1E)
    val BurgundyDark = Color(0xFF4E1414)
    val Golden = Color(0xFFFFB547)
    val GoldenSoft = Color(0xFFFFE2A8)
    val Orange = Color(0xFFE57A20)
    val Background = Color(0xFFFFF8EF)
    val Surface = Color(0xFFFFFCF7)
    val Card = Color(0xFFFFFFFF)
    val Text = Color(0xFF241916)
    val MutedText = Color(0xFF6E625B)
    val Success = Color(0xFF2F7D32)
    val Info = Color(0xFF236192)
    val Danger = Color(0xFFB3261E)
}

private val TioChepeColorScheme = lightColorScheme(
    primary = TioChepePalette.Burgundy,
    onPrimary = Color.White,
    secondary = TioChepePalette.Golden,
    onSecondary = TioChepePalette.Text,
    tertiary = TioChepePalette.Orange,
    background = TioChepePalette.Background,
    onBackground = TioChepePalette.Text,
    surface = TioChepePalette.Surface,
    onSurface = TioChepePalette.Text,
    error = TioChepePalette.Danger,
    onError = Color.White
)

@Composable
fun TioChepeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TioChepeColorScheme,
        content = content
    )
}
