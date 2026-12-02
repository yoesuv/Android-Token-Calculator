package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import com.yoesuv.tokencalculator.ui.theme.iconChipNeutralBg
import com.yoesuv.tokencalculator.ui.theme.iconChipNeutralFg
import com.yoesuv.tokencalculator.ui.theme.isDarkScheme
import com.yoesuv.tokencalculator.ui.theme.subtleBorder

/**
 * A brand mark and, where the brand needs one, its dark-surface variant.
 *
 * Most marks carry their own brand colour and read on either chip, so [dark]
 * defaults to [light] and there is nothing extra to ship. Marks drawn in
 * near-black ink are the exception: black is 18.4:1 on the light chip but only
 * 1.8:1 on the dark one, so they ship a white-ink twin instead.
 */
private data class ProviderLogo(val light: Int, val dark: Int = light) {
    fun resolve(isDark: Boolean): Int = if (isDark) dark else light
}

/**
 * Brand marks shipped as bitmap assets, keyed by the catalog's lowercase
 * provider namespace (`anthropic` in `anthropic/claude-sonnet-4-5`).
 *
 * Adding a brand is a one-line change here plus the PNG in `res/drawable`;
 * nothing else in the chip moves. Providers with no entry — and the API's
 * `other` bucket — fall back to the initial glyph.
 */
private val PROVIDER_LOGOS: Map<String, ProviderLogo> = mapOf(
    "amazon" to ProviderLogo(R.drawable.ic_bedrock),
    "aws" to ProviderLogo(R.drawable.ic_bedrock),
    "bedrock" to ProviderLogo(R.drawable.ic_bedrock),
    "anthropic" to ProviderLogo(R.drawable.ic_claude),
    "deepseek" to ProviderLogo(R.drawable.ic_deepseek),
    "google" to ProviderLogo(R.drawable.ic_gemini),
    "meta" to ProviderLogo(R.drawable.ic_meta),
    "x-ai" to ProviderLogo(R.drawable.ic_grok, dark = R.drawable.ic_grok_dark),
    "openai" to ProviderLogo(R.drawable.ic_openai, dark = R.drawable.ic_openai_dark),
    "minimax" to ProviderLogo(R.drawable.ic_minimax),
    "moonshotai" to ProviderLogo(R.drawable.ic_moonshot, dark = R.drawable.ic_moonshot_dark),
    "tencent" to ProviderLogo(R.drawable.ic_hunyuan),
    "z-ai" to ProviderLogo(R.drawable.ic_zhipu, dark = R.drawable.ic_zhipu_dark),
    "stepfun" to ProviderLogo(R.drawable.ic_stepfun, dark = R.drawable.ic_stepfun_dark),
    "upstage" to ProviderLogo(R.drawable.ic_upstage),
    "xiaomi" to ProviderLogo(R.drawable.ic_xiaomimimo, dark = R.drawable.ic_xiaomimimo_dark),
    "mistralai" to ProviderLogo(R.drawable.ic_mistral),
    "qwen" to ProviderLogo(R.drawable.ic_qwen),
)

/**
 * The bundled brand mark for [provider] for the scheme the chip is drawn in,
 * or null to use the initial glyph.
 *
 * [isDark] must come from `MaterialTheme.colorScheme.isDarkScheme` — the very
 * same signal the chip background resolves through — so the mark and the
 * surface behind it can never disagree.
 */
private fun providerLogo(provider: String, isDark: Boolean): Int? =
    PROVIDER_LOGOS[provider.trim().lowercase()]?.resolve(isDark)

/** 38dp chip with an 8dp gutter, so the mark reads as a logo and not a slab. */
private val ProviderLogoSize = 22.dp

/** The default chip size — the Vite `ProviderMark` mark. */
private val ProviderChipSize = 38.dp

/** Shared logo-to-chip ratio, so bitmap and fallback glyph scale identically. */
private val ProviderLogoRatio = ProviderLogoSize.value / ProviderChipSize.value

/**
 * Human-readable provider name for section headers and chips.
 *
 * The catalog keys providers by their API namespace (`anthropic`,
 * `moonshotai`, `x-ai`, …), which reads as machine noise in a heading. This
 * maps the namespaces that have a known brand spelling to it and falls back
 * to a title-cased namespace for anything new, so a provider added to the
 * catalog never renders as a blank or shouty label.
 */
private val PROVIDER_NAMES: Map<String, String> = mapOf(
    "amazon" to "Amazon",
    "aws" to "AWS",
    "bedrock" to "Amazon Bedrock",
    "anthropic" to "Anthropic",
    "deepseek" to "DeepSeek",
    "google" to "Google",
    "meta" to "Meta",
    "x-ai" to "xAI",
    "openai" to "OpenAI",
    "minimax" to "minimax",
    "moonshotai" to "Moonshot AI",
    "tencent" to "Tencent",
    "z-ai" to "Z.ai",
    "stepfun" to "StepFun",
    "upstage" to "Upstage",
    "xiaomi" to "Xiaomi",
    "mistralai" to "Mistral",
    "qwen" to "Qwen",
    "other" to "Other",
)

/** Brand spelling for [provider], or a title-cased fallback for unknown ones. */
fun providerDisplayName(provider: String): String {
    val key = provider.trim().lowercase()
    PROVIDER_NAMES[key]?.let { return it }
    if (key.isEmpty()) return "Other"
    return key.split('-', ' ', '_')
        .joinToString(" ") { part ->
            part.replaceFirstChar { it.uppercase() }
        }
}

/**
 * Shared provider chip — port of the Vite `ProviderMark` (`38px` brand mark
 * used by the picker grid, the picker slot strip, and the comparison slots).
 *
 * A provider with a bundled mark ([PROVIDER_LOGOS]) renders that logo; every
 * other provider renders the Vite fallback glyph — a capitalized initial in a
 * tinted chip — so no icon dependency is introduced and no provider is ever
 * left blank. Chip size, border, radius, and fallback tint mirror
 * `ProviderMark.css`.
 */
@Composable
fun ProviderMark(
    provider: String,
    modifier: Modifier = Modifier,
    size: Dp = ProviderChipSize,
) {
    // Resolved from the ColorScheme, never from isSystemInDarkTheme(): the app's
    // dark mode is a saved preference, so the two desync the moment the user
    // overrides the OS and the mark would land on the wrong chip.
    val logo = providerLogo(provider, MaterialTheme.colorScheme.isDarkScheme)
    // Every inner metric scales with the chip so the mark keeps its
    // proportions in the picker rows (34dp) and the selection chips.
    val radius = size * (9f / 38f)
    val glyphSize = size * ProviderLogoRatio
    Box(
        modifier = modifier
            .size(size)
            .background(
                color = MaterialTheme.colorScheme.iconChipNeutralBg,
                shape = RoundedCornerShape(radius),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.subtleBorder,
                shape = RoundedCornerShape(radius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (logo != null) {
            // Decorative: the model or provider name is always adjacent text
            // (Part 09 — no duplicate announcement for TalkBack).
            Image(
                painter = painterResource(logo),
                contentDescription = null,
                modifier = Modifier.size(glyphSize),
            )
        } else {
            // Pin font scale locally: the chip keeps its fixed dp geometry, so
            // a large system font would otherwise grow the glyph past the box.
            val unscaledDensity = LocalDensity.current.let { density ->
                Density(density.density)
            }
            CompositionLocalProvider(LocalDensity provides unscaledDensity) {
                Text(
                    text = provider.trim().uppercase().take(1).ifEmpty { "?" },
                    color = MaterialTheme.colorScheme.iconChipNeutralFg,
                    fontSize = (size.value * ProviderLogoRatio).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

/**
 * A bundled logo, a logo that swaps ink per scheme (openai), and the
 * initial-glyph fallback for unbundled providers.
 */
@Composable
private fun ProviderMarkRow() {
    Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ProviderMark("anthropic")
        ProviderMark("amazon")
        ProviderMark("openai")
        ProviderMark("moonshotai")
        ProviderMark("other")
        ProviderMark("")
    }
}

/**
 * The scheme is pinned explicitly rather than driven by `uiMode`, because that
 * is precisely how the app runs: `MainActivity` feeds the theme from the saved
 * preference, which is free to disagree with the OS. Pinning it here keeps the
 * preview honest and makes the dark openai mark deterministic.
 */
@Preview(name = "ProviderMark — light", showBackground = true, widthDp = 340, heightDp = 64)
@Composable
private fun ProviderMarkLightPreview() {
    TokenCalculatorTheme(darkTheme = false) { ProviderMarkRow() }
}

@Preview(name = "ProviderMark — dark", showBackground = true, widthDp = 340, heightDp = 64)
@Composable
private fun ProviderMarkDarkPreview() {
    TokenCalculatorTheme(darkTheme = true) { ProviderMarkRow() }
}
