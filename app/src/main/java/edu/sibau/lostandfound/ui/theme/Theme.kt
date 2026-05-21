package edu.sibau.lostandfound.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = SibauBlue,
    onPrimary = Color.White,
    secondary = SibauGreen,
    onSecondary = Color.White,
    tertiary = SibauGold,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFE8EEF4),
    onSurfaceVariant = TextMuted,
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CC8F0),
    onPrimary = Color(0xFF082236),
    secondary = Color(0xFF8BD7B3),
    onSecondary = Color(0xFF052F1C),
    tertiary = Color(0xFFF1CC6A),
    background = Color(0xFF101820),
    onBackground = Color(0xFFE8EEF4),
    surface = Color(0xFF17212B),
    onSurface = Color(0xFFE8EEF4),
    surfaceVariant = Color(0xFF253545),
    onSurfaceVariant = Color(0xFFCAD5E2),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun LostAndFoundTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
