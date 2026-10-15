package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.yoesuv.tokencalculator.ui.theme.AppTokens.background
import com.yoesuv.tokencalculator.ui.theme.AppTokens.border
import com.yoesuv.tokencalculator.ui.theme.AppTokens.foreground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.headingForeground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.mutedSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.panel
import com.yoesuv.tokencalculator.ui.theme.AppTokens.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.AppTokens.subtleSurface

/**
 * Material 3 schemes built exclusively from the Vite palette in [AppTokens] —
 * no default M3 colors, nothing invented. Both singletons are installed by
 * [TokenCalculatorTheme] and are also the identity keys the `ColorScheme`
 * extension properties in AppTokens.kt resolve against.
 */
internal val DarkTokenScheme = darkColorScheme(
    primary = Color(0xFFFF788D),        // accent
    onPrimary = Color(0xFF191816),      // background
    secondary = Color(0xFFD99C88),      // warm icon-chip foreground
    onSecondary = Color(0xFF3A2B24),
    background = background.dark,
    onBackground = foreground.dark,
    surface = panel.dark,               // cards, app bar, popovers
    onSurface = headingForeground.dark,
    surfaceVariant = subtleSurface.dark,
    onSurfaceVariant = mutedForeground.dark,
    outline = border.dark,
    outlineVariant = subtleBorder.dark,
    surfaceDim = background.dark,
    surfaceBright = panel.dark,
    surfaceContainerLowest = background.dark,
    surfaceContainerLow = background.dark,
    surfaceContainer = panel.dark,
    surfaceContainerHigh = panel.dark,
    surfaceContainerHighest = mutedSurface.dark,
    inverseSurface = headingForeground.dark,
    inverseOnSurface = background.dark,
)

internal val LightTokenScheme = lightColorScheme(
    primary = Color(0xFFBF3652),        // accent
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFB56D59),      // warm icon-chip foreground
    onSecondary = Color(0xFFF5E9E3),
    background = background.light,
    onBackground = foreground.light,
    surface = panel.light,
    onSurface = headingForeground.light,
    surfaceVariant = subtleSurface.light,
    onSurfaceVariant = mutedForeground.light,
    outline = border.light,
    outlineVariant = subtleBorder.light,
    surfaceDim = background.light,
    surfaceBright = panel.light,
    surfaceContainerLowest = background.light,
    surfaceContainerLow = background.light,
    surfaceContainer = panel.light,
    surfaceContainerHigh = panel.light,
    surfaceContainerHighest = mutedSurface.light,
    inverseSurface = headingForeground.light,
    inverseOnSurface = background.light,
)

@Composable
fun TokenCalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkTokenScheme else LightTokenScheme,
        typography = Typography,
        content = content,
    )
}
