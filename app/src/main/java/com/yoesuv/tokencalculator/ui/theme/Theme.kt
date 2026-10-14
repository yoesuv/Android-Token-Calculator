package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF788D),
    onPrimary = Color(0xFF191816),
    secondary = Color(0xFFD99C88),
    background = Color(0xFF191816),
    surface = Color(0xFF21201D),
    surfaceVariant = Color(0xFF262320),
    onBackground = Color(0xFFECEAE4),
    onSurface = Color(0xFFF2F0EA),
    onSurfaceVariant = Color(0xFFA5A29A),
    outline = Color(0xFF34322D),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFBF3652),
    onPrimary = Color.White,
    secondary = Color(0xFFB56D59),
    background = Color(0xFFF7F6F2),
    surface = Color.White,
    surfaceVariant = Color(0xFFFCFAF8),
    onBackground = Color(0xFF24231F),
    onSurface = Color(0xFF272620),
    onSurfaceVariant = Color(0xFF706E68),
    outline = Color(0xFFE4E1DA),
)

@Composable
fun TokenCalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
