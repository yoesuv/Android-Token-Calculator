package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized design tokens — the exact light/dark palette of the Vite app
 * (docs/mobile-ui-ux/01-theme-typography.md). No default Material colors and no
 * invented values: every role maps 1:1 to a Vite semantic token.
 *
 * These raw tokens are the single source of truth. [Theme.kt] maps them onto
 * Material 3 `ColorScheme` roles (via `lightColorScheme`/`darkColorScheme`) and
 * exposes the non-M3 tokens (focus ring, icon chips, CTA, section shadow) as
 * `ColorScheme` extension properties so every screen pulls from the same
 * semantic roles.
 */
object AppTokens {

    // --- Page canvas + surfaces -------------------------------------------
    val background = ColorSchemePair(Color(0xFFF7F6F2), Color(0xFF191816))
    val panel = ColorSchemePair(Color(0xFFFFFFFF), Color(0xFF21201D)) // cards, app bar, popovers
    val subtleSurface = ColorSchemePair(Color(0xFFFCFAF8), Color(0xFF262320))
    val mutedSurface = ColorSchemePair(Color(0xFFFAFBFD), Color(0xFF1E2127))

    // --- Foregrounds -------------------------------------------------------
    val foreground = ColorSchemePair(Color(0xFF24231F), Color(0xFFECEAE4))
    val headingForeground = ColorSchemePair(Color(0xFF272620), Color(0xFFF2F0EA))
    val mutedForeground = ColorSchemePair(Color(0xFF706E68), Color(0xFFA5A29A))
    val subtleForeground = ColorSchemePair(Color(0xFF8A8880), Color(0xFF7D7A72))

    // --- Borders -----------------------------------------------------------
    val border = ColorSchemePair(Color(0xFFE4E1DA), Color(0xFF34322D))
    val subtleBorder = ColorSchemePair(Color(0xFFE8E6E0), Color(0xFF2A2925))

    // --- Brand accent (shared pair, distinct per mode) ---------------------
    val accent = ColorSchemePair(Color(0xFFBF3652), Color(0xFFFF788D))

    // --- Form controls -----------------------------------------------------
    val inputBackground = ColorSchemePair(Color(0xFFFAFAFA), Color(0xFF1B1A18))

    // Focus rings are SOLID, high-contrast grays — the only focus indicator
    // everywhere it is used. They must clear WCAG 1.4.11 3:1 (they clear with
    // ≥6.8:1). Never replace with an alpha-thinned ring (composites to ~1.2:1
    // and vanishes for keyboard users).
    val focusIndicator = ColorSchemePair(Color(0xFF595750), Color(0xFFB5B2AA))

    // --- Icon chips --------------------------------------------------------
    val iconChipNeutralBg = ColorSchemePair(Color(0xFFF0F0F0), Color(0xFF2D2B27))
    val iconChipNeutralFg = ColorSchemePair(Color(0xFF555555), Color(0xFFB5B2AA))
    val iconChipWarmBg = ColorSchemePair(Color(0xFFF5E9E3), Color(0xFF3A2B24))
    val iconChipWarmFg = ColorSchemePair(Color(0xFFB56D59), Color(0xFFD99C88))
    val iconChipCoolBg = ColorSchemePair(Color(0xFFE8EEF7), Color(0xFF242B36))
    val iconChipCoolFg = ColorSchemePair(Color(0xFF52729F), Color(0xFF8FA9CD))

    // --- Status indicators -------------------------------------------------
    val availabilityCheck = ColorSchemePair(Color(0xFF477153), Color(0xFF7AA888))

    // --- Solid CTA (inverted pair) -----------------------------------------
    val ctaBackground = ColorSchemePair(Color(0xFF111111), Color(0xFFF2F0EA))
    val ctaForeground = ColorSchemePair(Color(0xFFFFFFFF), Color(0xFF191816))

    // --- Section shadow ----------------------------------------------------
    // Vite: `0 16px 40px #302a1710` (light) / `0 16px 40px #00000059` (dark).
    // Encoded as (offsetY, blur, color) in px, mirroring the CSS shorthand.
    val sectionShadow = ShadowPair(
        light = ShadowSpec(offsetY = 16f, blur = 40f, color = Color(0x10302A17)),
        dark = ShadowSpec(offsetY = 16f, blur = 40f, color = Color(0x59000000)),
    )

    /** A color token with explicit light/dark values. */
    data class ColorSchemePair(val light: Color, val dark: Color) {
        fun resolve(useDark: Boolean): Color = if (useDark) dark else light
    }

    data class ShadowSpec(val offsetY: Float, val blur: Float, val color: Color)

    data class ShadowPair(val light: ShadowSpec, val dark: ShadowSpec) {
        fun resolve(useDark: Boolean): ShadowSpec = if (useDark) dark else light
    }
}

/**
 * Non-Material-3 design tokens, exposed as `ColorScheme` extension properties so
 * screens reference a single semantic source (e.g. `colorScheme.focusIndicator`).
 * The values are resolved from [AppTokens] for the active [ColorScheme]'s mode.
 */
val androidx.compose.material3.ColorScheme.focusIndicator: Color
    get() = AppTokens.focusIndicator.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.inputBackground: Color
    get() = AppTokens.inputBackground.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.headingForeground: Color
    get() = AppTokens.headingForeground.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.mutedForeground: Color
    get() = AppTokens.mutedForeground.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.subtleForeground: Color
    get() = AppTokens.subtleForeground.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.subtleBorder: Color
    get() = AppTokens.subtleBorder.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.subtleSurface: Color
    get() = AppTokens.subtleSurface.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.mutedSurface: Color
    get() = AppTokens.mutedSurface.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.panel: Color
    get() = AppTokens.panel.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.iconChipNeutralBg: Color
    get() = AppTokens.iconChipNeutralBg.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.iconChipNeutralFg: Color
    get() = AppTokens.iconChipNeutralFg.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.iconChipWarmBg: Color
    get() = AppTokens.iconChipWarmBg.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.iconChipWarmFg: Color
    get() = AppTokens.iconChipWarmFg.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.iconChipCoolBg: Color
    get() = AppTokens.iconChipCoolBg.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.iconChipCoolFg: Color
    get() = AppTokens.iconChipCoolFg.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.availabilityCheck: Color
    get() = AppTokens.availabilityCheck.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.ctaBackground: Color
    get() = AppTokens.ctaBackground.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.ctaForeground: Color
    get() = AppTokens.ctaForeground.resolve(darkScheme())

/**
 * Resolves whether [this] color scheme is the dark scheme by comparing against
 * the canonical pair built in [Theme.kt] (same package). `TokenCalculatorTheme`
 * only ever installs those two singletons, so identity comparison is exact.
 */
private fun androidx.compose.material3.ColorScheme.darkScheme(): Boolean =
    this === DarkTokenScheme
