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
    // Dark borders are deliberately lighter than the Vite literal (#34322D /
    // #2A2925): those values sit ~1.2:1 against dark surfaces, so every card
    // edge, field outline and pill border disappeared into the canvas. These
    // clear a visible hairline — `border` 2.3:1 on the input fill and 1.9:1 on
    // a card, `subtleBorder` 1.4:1 on the app bar — without leaving the
    // palette's warm-neutral hue family. Light values are unchanged.
    val border = ColorSchemePair(Color(0xFFE4E1DA), Color(0xFF5A544A))
    val subtleBorder = ColorSchemePair(Color(0xFFE8E6E0), Color(0xFF453F37))

    // --- Elevated section cards --------------------------------------------
    // The Vite palette has no "raised" surface: its dark panel (#21201D) is the
    // app bar, and cards there were painted with the page canvas (#191816), so
    // every section rendered completely flat. `cardSurface` is the missing
    // elevated plane — one step lighter than the bar (+8 L*) so cards read as
    // separate objects; its border is transparent in light, where the section
    // shadow already does that job.
    //
    // Light must be `panel` (#FFFFFF), the palette's own "Panel (cards, app
    // bar, popovers)" role — NOT the page background (#F7F6F2). The two light
    // values diverged when this pair was introduced: dark needed a lift over
    // #191816, and `background.light` was reused as the light half, which
    // painted every section card the same colour as the canvas so no card read
    // as a card (the app bar stayed white and became the brightest plane on
    // screen). Both halves are now a real lift: +100 % lightness in light,
    // +8 L* in dark.
    val cardSurface = ColorSchemePair(panel.light, Color(0xFF2E2A25))
    val cardBorder = ColorSchemePair(Color(0x00000000), Color(0xFF453F37))

    // App bar bottom edge. Light separates on its own (white panel on a #F7F6F2
    // canvas, plus the section shadow); dark puts #21201D on #191816 — 1.07:1 —
    // so the chrome boundary vanished. Transparent in light keeps the existing
    // rendering byte-identical.
    val barDivider = ColorSchemePair(Color(0x00000000), Color(0xFF453F37))

    // --- Coverage block (M3 `primaryContainer` / `onPrimaryContainer`) ------
    // Previously inherited from M3 baseline, which the dark theme sold as a
    // saturated indigo slab (#4F378B) — a hue this warm-neutral palette never
    // uses, sitting on a card that no longer had an edge. Light keeps M3's
    // exact pair (#EADDFF lavender / #21005D), byte-for-byte. Dark is the same
    // lavender re-expressed for a dark surface: a deep muted violet one step
    // off the card (1.17:1), accent pink at 4.8:1 and the caption at 9.6:1.
    val coverageSurface = ColorSchemePair(Color(0xFFEADDFF), Color(0xFF3B3050))
    val onCoverageSurface = ColorSchemePair(Color(0xFF21005D), Color(0xFFE9E1F5))
    // Light had no edge on this block and keeps none (transparent is skipped);
    // dark gets a violet hairline so the block reads as a distinct inset panel
    // even before you notice its fill.
    val coverageBorder = ColorSchemePair(Color(0x00000000), Color(0xFF554668))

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
    // Dark chip bg lifted with the card it sits on (was #2D2B27 = 1.0:1 against
    // the raised card surface, i.e. invisible); glyph keeps 5.6:1 on it.
    val iconChipNeutralBg = ColorSchemePair(Color(0xFFF0F0F0), Color(0xFF3C372F))
    val iconChipNeutralFg = ColorSchemePair(Color(0xFF555555), Color(0xFFB5B2AA))
    val iconChipWarmBg = ColorSchemePair(Color(0xFFF5E9E3), Color(0xFF3A2B24))
    val iconChipWarmFg = ColorSchemePair(Color(0xFFB56D59), Color(0xFFD99C88))
    val iconChipCoolBg = ColorSchemePair(Color(0xFFE8EEF7), Color(0xFF242B36))
    val iconChipCoolFg = ColorSchemePair(Color(0xFF52729F), Color(0xFF8FA9CD))

    // --- Secondary container (M3 `secondaryContainer` / `onSecondaryContainer`) ---
    // Reuses the warm icon-chip pair as the tonal container, with the warm
    // dark/light values as text, so FilledTonalButton, selected FilterChip and
    // tonal pills stay inside the brand palette instead of M3 baseline.
    val secondaryContainer = ColorSchemePair(Color(0xFFF5E9E3), Color(0xFF3A2B24))
    val onSecondaryContainer = ColorSchemePair(Color(0xFF3A2B24), Color(0xFFF5E9E3))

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

val androidx.compose.material3.ColorScheme.cardSurface: Color
    get() = AppTokens.cardSurface.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.cardBorder: Color
    get() = AppTokens.cardBorder.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.barDivider: Color
    get() = AppTokens.barDivider.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.coverageSurface: Color
    get() = AppTokens.coverageSurface.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.onCoverageSurface: Color
    get() = AppTokens.onCoverageSurface.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.coverageBorder: Color
    get() = AppTokens.coverageBorder.resolve(darkScheme())

/**
 * True when this scheme is the dark one. Screens and shared modifiers must use
 * THIS instead of `isSystemInDarkTheme()`: the app has its own persisted theme
 * toggle, so with the OS in light mode and the user in dark mode the platform
 * helper reports `false` — which silently stripped dark cards of their surface,
 * border and shadow.
 */
val androidx.compose.material3.ColorScheme.isDarkScheme: Boolean
    get() = darkScheme()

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

/** Cool brand tone (re-used for output share) so it reads distinct from input. */
val androidx.compose.material3.ColorScheme.coolFg: Color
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
