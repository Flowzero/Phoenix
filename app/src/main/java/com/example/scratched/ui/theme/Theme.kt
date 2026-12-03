package com.example.scratched.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF734FFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF302755),
    onPrimaryContainer = Color(0xFFE4DAFF),
    secondaryContainer = Color(0xFF292C43),
    onSecondaryContainer = Color(0xFFD3C7FF),
    background = Color(0xFF11121D),
    onBackground = Color(0xFFF5F5FF),
    surface = Color(0xFF222438),
    onSurface = Color(0xFFF5F5FF),
    surfaceVariant = Color(0xFF292C43),
    onSurfaceVariant = Color(0xFFB0B5CE),
    outline = Color(0xFF6D708B),
    outlineVariant = Color(0xFF3A3D57),
    error = Color(0xFFFFB4BA),
    errorContainer = Color(0xFF452B3A),
    onErrorContainer = Color(0xFFFFD9DF)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF5958D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5E7FF),
    onPrimaryContainer = Color(0xFF403CB7),
    secondaryContainer = Color(0xFFEBEDF8),
    onSecondaryContainer = Color(0xFF494E72),
    background = Color(0xFFF1F3F8),
    onBackground = Color(0xFF252944),
    surface = Color.White,
    onSurface = Color(0xFF252944),
    surfaceVariant = Color(0xFFF1F3F8),
    onSurfaceVariant = Color(0xFF626B86),
    outline = Color(0xFF7B829B),
    outlineVariant = Color(0xFFDCE0EE),
    error = Color(0xFF9B2846),
    errorContainer = Color(0xFFFCEBF0),
    onErrorContainer = Color(0xFF791632)
)

private val PhoenixShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

internal val LocalPhoenixDarkTheme = staticCompositionLocalOf { false }

@Composable
fun ScratchedTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalPhoenixDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            shapes = PhoenixShapes,
            content = content
        )
    }
}
