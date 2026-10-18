package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.border
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.ui.theme.cardBorder
import com.yoesuv.tokencalculator.ui.theme.cardSurface
import com.yoesuv.tokencalculator.ui.theme.isDarkScheme

/**
 * Shared section-card styling extracted from [CalculatorScreen] so the picker
 * and calculator surfaces share the same elevated-card treatment. The card
 * container is an explicit token (`cardSurface`) that is one step lighter than
 * the app bar in dark and byte-identical to the old canvas value in light; the
 * light shadow is skipped in dark (a warm shadow cannot darken a near-black
 * canvas) in favour of a hairline border.
 */
@Composable
fun elevatedCardColors(): androidx.compose.material3.CardColors =
    CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.cardSurface,
    )

/**
 * Hairline that is skipped entirely when its token is transparent, so light
 * mode keeps exactly the rendering it had before these dark-mode tokens existed.
 */
@Composable
fun Modifier.insetBorder(color: Color, shape: Shape): Modifier =
    if (color.alpha > 0f) this.border(width = 1.dp, color = color, shape = shape) else this

/** Dark sections get a 1dp hairline; light relies on the section shadow alone. */
@Composable
fun Modifier.elevatedCardBorder(shape: Shape): Modifier =
    insetBorder(color = MaterialTheme.colorScheme.cardBorder, shape = shape)

/**
 * Dark sections must not paint a shadow: the palette's dark shadow
 * (`#00000059`, 35% black) is correct in CSS but Compose's `dropShadow` has no
 * light source to fall off against a near-black canvas, so it only muddies the
 * card edge. The hairline border carries the separation instead.
 */
@Composable
fun sectionCardElevation(): CardElevation =
    CardDefaults.elevatedCardElevation(
        defaultElevation = if (MaterialTheme.colorScheme.isDarkScheme) 0.dp else 1.dp,
    )
