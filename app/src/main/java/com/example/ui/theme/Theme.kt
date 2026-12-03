package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NuviaDarkColorScheme = darkColorScheme(
    primary = NuviaVioletGlow,
    onPrimary = Color(0xFF0E0B1A),
    primaryContainer = Color(0xFF2B214A),
    onPrimaryContainer = Color(0xFFEDE9FE),

    secondary = NuviaViolet,
    onSecondary = Color(0xFFF8FAFC),
    secondaryContainer = Color(0xFF221B38),
    onSecondaryContainer = Color(0xFFDDD6FE),

    tertiary = NuviaCyanGlow,
    onTertiary = Color(0xFF130F24),

    background = NuviaBackground,
    onBackground = NuviaTextPrimary,

    surface = NuviaSurface,
    onSurface = NuviaTextPrimary,
    surfaceVariant = NuviaSurfaceVariant,
    onSurfaceVariant = NuviaTextSecondary,

    outline = NuviaCardBorder,
    outlineVariant = Color(0xFF202330),

    error = NuviaError,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NuviaDarkColorScheme,
        typography = Typography,
        content = content
    )
}
