package com.yoesuv.tokencalculator.ui.components

import android.content.res.Configuration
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import com.yoesuv.tokencalculator.ui.theme.iconChipNeutralBg
import com.yoesuv.tokencalculator.ui.theme.iconChipNeutralFg
import com.yoesuv.tokencalculator.ui.theme.subtleBorder

/**
 * Brand marks shipped as bitmap assets, keyed by the catalog's lowercase
 * provider namespace (`anthropic` in `anthropic/claude-sonnet-4-5`).
 *
 * Adding a brand is a one-line change here plus the PNG in `res/drawable`;
 * nothing else in the chip moves. Providers with no entry — and the API's
 * `other` bucket — fall back to the initial glyph.
 */
private val PROVIDER_LOGOS: Map<String, Int> = mapOf(
    "anthropic" to R.drawable.ic_claude,
    "deepseek" to R.drawable.ic_deepseek,
    "google" to R.drawable.ic_gemini,
    "meta" to R.drawable.ic_meta,
    "x-ai" to R.drawable.ic_grok,
    "openai" to R.drawable.ic_openai,
    "minimax" to R.drawable.ic_minimax,
    "moonshotai" to R.drawable.ic_moonshot,
    "tencent" to R.drawable.ic_hunyuan,
    "z-ai" to R.drawable.ic_zhipu,
    "stepfun" to R.drawable.ic_stepfun,
    "upstage" to R.drawable.ic_upstage,
    "xiaomi" to R.drawable.ic_xiaomimimo,
    "mistralai" to R.drawable.ic_mistral,
    "qwen" to R.drawable.ic_qwen,
)

/** The bundled brand mark for [provider], or null to use the initial glyph. */
private fun providerLogo(provider: String): Int? = PROVIDER_LOGOS[provider.trim().lowercase()]

/** 38dp chip with an 8dp gutter, so the mark reads as a logo and not a slab. */
private val ProviderLogoSize = 22.dp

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
fun ProviderMark(provider: String, modifier: Modifier = Modifier) {
    val logo = providerLogo(provider)
    Box(
        modifier = modifier
            .size(38.dp)
            .background(
                color = MaterialTheme.colorScheme.iconChipNeutralBg,
                shape = RoundedCornerShape(9.dp),
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.subtleBorder,
                shape = RoundedCornerShape(9.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (logo != null) {
            // Decorative: the model or provider name is always adjacent text
            // (Part 09 — no duplicate announcement for TalkBack).
            Image(
                painter = painterResource(logo),
                contentDescription = null,
                modifier = Modifier.size(ProviderLogoSize),
            )
        } else {
            Text(
                text = provider.uppercase().take(1).ifEmpty { "?" },
                color = MaterialTheme.colorScheme.iconChipNeutralFg,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

/** A bundled logo next to the initial-glyph fallback for unbundled providers. */
@Preview(name = "ProviderMark — light", showBackground = true, widthDp = 300, heightDp = 64)
@Preview(
    name = "ProviderMark — dark",
    showBackground = true,
    widthDp = 300,
    heightDp = 64,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProviderMarkPreview() {
    TokenCalculatorTheme {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProviderMark("anthropic")
            ProviderMark("openai")
            ProviderMark("moonshotai")
            ProviderMark("other")
            ProviderMark("")
        }
    }
}
