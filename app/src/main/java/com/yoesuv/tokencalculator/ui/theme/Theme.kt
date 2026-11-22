package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.yoesuv.tokencalculator.ui.theme.AppTokens.accent
import com.yoesuv.tokencalculator.ui.theme.AppTokens.background
import com.yoesuv.tokencalculator.ui.theme.AppTokens.cardSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.coverageSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.fieldOutline
import com.yoesuv.tokencalculator.ui.theme.AppTokens.foreground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.headingForeground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.iconChipWarmBg
import com.yoesuv.tokencalculator.ui.theme.AppTokens.iconChipWarmFg
import com.yoesuv.tokencalculator.ui.theme.AppTokens.mutedForeground
import com.yoesuv.tokencalculator.ui.theme.AppTokens.mutedSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.onAccent
import com.yoesuv.tokencalculator.ui.theme.AppTokens.onCoverageSurface
import com.yoesuv.tokencalculator.ui.theme.AppTokens.onSecondaryContainer
import com.yoesuv.tokencalculator.ui.theme.AppTokens.onWarmAccent
import com.yoesuv.tokencalculator.ui.theme.AppTokens.panel
import com.yoesuv.tokencalculator.ui.theme.AppTokens.secondaryContainer
import com.yoesuv.tokencalculator.ui.theme.AppTokens.subtleBorder
import com.yoesuv.tokencalculator.ui.theme.AppTokens.subtleSurface

/**
 * Material 3 schemes built exclusively from the Vite palette in [AppTokens] —
 * no default M3 colors, nothing invented. Both singletons are installed by
 * [TokenCalculatorTheme] and are also the identity keys the `ColorScheme`
 * extension properties in AppTokens.kt resolve against.
 */
internal val DarkTokenScheme = darkColorScheme(
    primary = accent.dark,                 // accent
    onPrimary = onAccent.dark,             // reads on the dark pink
    secondary = iconChipWarmFg.dark,       // warm icon-chip foreground
    onSecondary = iconChipWarmBg.dark,
    background = background.dark,
    onBackground = foreground.dark,
    surface = panel.dark,                  // cards, app bar, popovers
    onSurface = headingForeground.dark,
    surfaceVariant = subtleSurface.dark,
    onSurfaceVariant = mutedForeground.dark,
    // Field and control outlines must stay visible against BOTH the input fill
    // (#1B1A18) and a card — see [fieldOutline] for why dark is lighter than
    // the palette's #34322D.
    outline = fieldOutline.dark,
    outlineVariant = subtleBorder.dark,
    // Dark cards use the explicit `cardSurface` token (+8 L* over the app bar).
    // `surfaceContainerLow` is pinned to that same lifted plane so M3 sheets
    // and dialogs inherit it (see `usageEditorContainerColor`); the dark M3
    // tonal scale is intentionally not monotonic here.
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
    tertiary = iconChipWarmFg.dark,
    onTertiary = onWarmAccent.dark,
    tertiaryContainer = iconChipWarmBg.dark,
    onTertiaryContainer = onSecondaryContainer.dark,
)

internal val LightTokenScheme = lightColorScheme(
    primary = accent.light,                // accent
    onPrimary = onAccent.light,
    secondary = iconChipWarmFg.light,      // warm icon-chip foreground
    onSecondary = iconChipWarmBg.light,
    background = background.light,
    onBackground = foreground.light,
    surface = panel.light,
    onSurface = headingForeground.light,
    surfaceVariant = subtleSurface.light,
    onSurfaceVariant = mutedForeground.light,
    outline = fieldOutline.light,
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
    tertiary = iconChipWarmFg.light,
    onTertiary = onWarmAccent.light,
    tertiaryContainer = iconChipWarmBg.light,
    onTertiaryContainer = onSecondaryContainer.light,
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
