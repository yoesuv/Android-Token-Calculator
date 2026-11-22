package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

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

    // Text/icon colour that reads on [accent]: white on the light crimson,
    // the page canvas on the dark pink.
    val onAccent = ColorSchemePair(Color(0xFFFFFFFF), Color(0xFF191816))

    // Text/icon colour that reads on the warm icon-chip / tertiary fills.
    val onWarmAccent = ColorSchemePair(Color(0xFFFFFFFF), Color(0xFF3A2B24))

    // --- Usage mix: the INPUT share (cache = [accent], output = iconChipCoolFg) --
    // The three shares need to separate as HUES, not lightness: they sit side by
    // side in a 10 dp bar at near-identical L*, so a tonal ramp makes the edges
    // vanish. This amber replaces the warm icon-chip tone (#B56D59) in that slot
    // because crimson and that muted terracotta are only 31.5 dE apart for normal
    // vision and collapse to dE 6 / 6.0 (light/dark) under simulated
    // deuteranopia — i.e. cache and input merged into one blob for ~5 % of users.
    // Amber sits 62+ dE from both neighbours and keeps >= 37 dE after the
    // simulation, and it clears WCAG 1.4.11's 3:1 non-text minimum on every plane
    // it is painted on: 3.8:1 on the #FFFFFF panel, 3.7:1 on the #FCFAF8 track
    // (light) and 7.3:1 / 8.1:1 on the #2E2A25 card and #262320 track (dark).
    // This is the one value not in the Vite table; cache and output are both
    // existing documented tokens, so two thirds of the triad is still literal.
    val usageMixInput = ColorSchemePair(Color(0xFFA87B17), Color(0xFFE3B34C))

    // --- Field and control outlines ----------------------------------------
    // Light reuses the palette border; dark needs a light warm gray so the
    // outline stays legible against BOTH the input fill (#1B1A18) and a card
    // (3.3:1 on a card, 2.3:1 on the fill) instead of the palette's #34322D,
    // which read as ~1.2:1 and made every text field look borderless.
    val fieldOutline = ColorSchemePair(border.light, Color(0xFF7A7164))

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

/**
 * The usage-mix segment colours, named per share: [UsageMixColors.cache],
 * [UsageMixColors.input], [UsageMixColors.output].
 *
 * cache = the brand accent, input = [AppTokens.usageMixInput] amber,
 * output = the cool icon-chip tone. Three distinct hues, deliberately: see
 * [AppTokens.usageMixInput] for why the warm chip tone lost its slot.
 *
 * A named holder instead of a positional `List<Color>`: both the calculator's
 * mix bar and the composition sheet draw from this one value, so the two can
 * never disagree about which share owns which tone, and adding/reordering
 * shares cannot silently mis-paint a segment by index.
 */
data class UsageMixColors(val cache: Color, val input: Color, val output: Color)

/**
 * Resolves [UsageMixColors] for the active theme, remembered per mode so
 * recompositions reuse the same immutable instance instead of re-resolving
 * three tokens and reallocating on every read.
 */
@Composable
fun rememberUsageMixColors(): UsageMixColors {
    val dark = MaterialTheme.colorScheme.darkScheme()
    return remember(dark) {
        UsageMixColors(
            cache = AppTokens.accent.resolve(dark),
            input = AppTokens.usageMixInput.resolve(dark),
            output = AppTokens.iconChipCoolFg.resolve(dark),
        )
    }
}

val androidx.compose.material3.ColorScheme.availabilityCheck: Color
    get() = AppTokens.availabilityCheck.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.ctaBackground: Color
    get() = AppTokens.ctaBackground.resolve(darkScheme())

val androidx.compose.material3.ColorScheme.ctaForeground: Color
    get() = AppTokens.ctaForeground.resolve(darkScheme())

/**
 * Resolves whether [this] color scheme is a dark one.
 *
 * [TokenCalculatorTheme] installs only the two canonical singletons, so those
 * are answered by identity — exact, no arithmetic. Anything else (a
 * `copy(primary = …)` of a canonical scheme, a preview scheme, a future third
 * theme) falls back to the canvas colour: derived schemes keep the canvas they
 * were copied from, and for an unknown scheme the canvas is what every token
 * pairing in [AppTokens] keys off anyway. A bare `this === DarkTokenScheme`
 * silently reported light for any such copy, inverting every non-M3 token.
 */
private fun androidx.compose.material3.ColorScheme.darkScheme(): Boolean = when {
    this === DarkTokenScheme -> true
    this === LightTokenScheme -> false
    background == AppTokens.background.dark -> true
    background == AppTokens.background.light -> false
    else -> background.luminance() < 0.5f
}
