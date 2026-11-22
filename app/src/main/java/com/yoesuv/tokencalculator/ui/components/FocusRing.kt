package com.yoesuv.tokencalculator.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.ui.theme.focusIndicator

/**
 * Deliberate SOLID focus ring in the palette's focus-indicator color
 * (docs/mobile-ui-ux/01-theme-typography.md). A solid stroke — never an
 * alpha-thinned ring: an alpha ring composites to ~1.2:1 contrast and vanishes
 * for keyboard users, while the solid token clears WCAG 1.4.11 3:1 with ≥6.8:1.
 *
 * Must be called from a composable context (the default [color] reads the
 * current [MaterialTheme.colorScheme.focusIndicator] token). Apply AFTER the
 * interaction target (clickable / focusable) so the ring renders over it:
 * the target's own focus state drives the ring, so no extra focus stop is
 * added. For example:
 *
 * ```
 * OutlinedTextField(..., modifier = Modifier.solidFocusRing())
 * ```
 *
 * The ring is drawn inset by [padding] + half the stroke width so a 2dp ring
 * never clips at the element edges. [shape] controls the corner radii.
 */
@Composable
fun Modifier.solidFocusRing(
    width: Dp = 2.dp,
    color: Color = MaterialTheme.colorScheme.focusIndicator,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
    padding: Dp = 0.dp,
): Modifier {
    var focused by remember { mutableStateOf(false) }
    // Resolve the color once at composition (the @Composable default above reads
    // MaterialTheme); the draw closure then just uses the captured value.
    val ringColor = color
    return this
        .onFocusChanged { focused = it.hasFocus }
        .drawWithContent {
            drawContent()
            if (focused) {
                // Inset by half the stroke plus the caller's padding so the
                // stroke's outer edge lands *inside* the element: a stroke is
                // centred on its outline, so drawing at the full size would
                // put half of it outside the bounds.
                val inset = (width / 2f + padding).toPx()
                val outline = shape.createOutline(
                    Size(
                        (size.width - inset * 2f).coerceAtLeast(0f),
                        (size.height - inset * 2f).coerceAtLeast(0f),
                    ),
                    layoutDirection,
                    this,
                )
                translate(left = inset, top = inset) {
                    drawOutline(
                        outline = outline,
                        color = ringColor,
                        style = Stroke(width.toPx(), cap = StrokeCap.Round),
                    )
                }
            }
        }
}
