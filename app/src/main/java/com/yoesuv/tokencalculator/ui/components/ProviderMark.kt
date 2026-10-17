package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yoesuv.tokencalculator.ui.theme.iconChipNeutralBg
import com.yoesuv.tokencalculator.ui.theme.iconChipNeutralFg
import com.yoesuv.tokencalculator.ui.theme.subtleBorder

/**
 * Shared provider chip — port of the Vite `ProviderMark` (`38px` brand mark
 * used by the picker grid, the picker slot strip, and the comparison slots).
 *
 * The web app renders brand SVGs from `@lobehub/icons` and falls back to a
 * capitalized initial for unknown providers; the Android port always renders
 * the fallback glyph — a colored initial in a tinted chip — so no icon
 * dependency is introduced and every provider gets the same neutral, branded
 * treatment. Chip size, border, radius, and tint mirror `ProviderMark.css`.
 */
@Composable
fun ProviderMark(provider: String, modifier: Modifier = Modifier) {
    val glyph = provider.uppercase().take(1).ifEmpty { "?" }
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
        Text(
            text = glyph,
            color = MaterialTheme.colorScheme.iconChipNeutralFg,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
