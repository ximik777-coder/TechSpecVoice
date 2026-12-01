package com.example.techspecvoice.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NeonGreen = Color(0xFF00FF41)
val NeonGreenDim = Color(0xFF00C853)
val MatrixBlack = Color(0xFF050505)
val MatrixSurface = Color(0xFF0B0F0B)
val MatrixSurfaceVariant = Color(0xFF122012)
val MatrixOnSurface = Color(0xFFC8FFD0)

private val MatrixColors = darkColorScheme(
    primary = NeonGreen,
    onPrimary = MatrixBlack,
    primaryContainer = Color(0xFF003B0F),
    onPrimaryContainer = NeonGreen,
    secondary = NeonGreenDim,
    onSecondary = MatrixBlack,
    background = MatrixBlack,
    onBackground = MatrixOnSurface,
    surface = MatrixSurface,
    onSurface = MatrixOnSurface,
    surfaceVariant = MatrixSurfaceVariant,
    onSurfaceVariant = Color(0xFF7FD98A),
    error = Color(0xFFFF5252),
    onError = MatrixBlack,
    outline = Color(0xFF1E5A28)
)

@Composable
fun TechSpecVoiceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MatrixColors,
        typography = AppTypography,
        content = content
    )
}
