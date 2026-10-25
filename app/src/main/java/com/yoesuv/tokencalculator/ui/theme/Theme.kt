package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.yoesuv.tokencalculator.ui.theme.AppTokens.background
import com.yoesuv.tokencalculator.ui.theme.AppTokens.border
import com.yoesuv.tokencalculator.ui.theme.AppTokens.cardSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.foreground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.headingForeground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.mutedSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.panel
import com.yoesuv.tokencalculator.ui.theme.AppTokens.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.AppTokens.subtleSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.coverageSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.onCoverageSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.secondaryContainer
import com.yoesuv.tokencalculator.ui.theme.AppTokens.onSecondaryContainer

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
    // Field and control outlines must stay visible against BOTH the input fill
    // (#1B1A18) and a card, so `outline` is a light warm gray (3.3:1 on a card,
    // 2.3:1 on the fill) instead of the palette's #34322D, which read as
    // ~1.2:1 and made every text field look borderless in dark mode.
    outline = Color(0xFF7A7164),
    outlineVariant = subtleBorder.dark,
    // Dark cards sit on `cardSurface`, not on `surfaceContainerLow` (which is
    // the page canvas here, i.e. no lift at all).
    surfaceDim = background.dark,
    surfaceBright = panel.dark,
    surfaceContainerLowest = background.dark,
    surfaceContainerLow = cardSurface.dark,
    surfaceContainer = panel.dark,
    surfaceContainerHigh = panel.dark,
    surfaceContainerHighest = mutedSurface.dark,
    inverseSurface = headingForeground.dark,
    inverseOnSurface = background.dark,
    // Coverage block: was M3 baseline indigo (#4F378B).
    primaryContainer = coverageSurface.dark,
    onPrimaryContainer = onCoverageSurface.dark,
    secondaryContainer = secondaryContainer.dark,
    onSecondaryContainer = onSecondaryContainer.dark,
    // Warm brand tone for warning/notice surfaces (About disclaimer card).
    tertiary = AppTokens.iconChipWarmFg.dark,
    onTertiary = Color(0xFF3A2B24),
    tertiaryContainer = AppTokens.iconChipWarmBg.dark,
    onTertiaryContainer = Color(0xFFF5E9E3),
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
    surfaceContainerLow = cardSurface.light,
    surfaceContainer = panel.light,
    surfaceContainerHigh = panel.light,
    surfaceContainerHighest = mutedSurface.light,
    inverseSurface = headingForeground.light,
    inverseOnSurface = background.light,
    // Same pair the light theme already rendered (M3 baseline values).
    primaryContainer = coverageSurface.light,
    onPrimaryContainer = onCoverageSurface.light,
    secondaryContainer = secondaryContainer.light,
    onSecondaryContainer = onSecondaryContainer.light,
    // Warm brand tone for warning/notice surfaces (About disclaimer card).
    tertiary = AppTokens.iconChipWarmFg.light,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = AppTokens.iconChipWarmBg.light,
    onTertiaryContainer = Color(0xFF3A2B24),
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
