package com.yoesuv.tokencalculator.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import com.yoesuv.tokencalculator.ui.theme.AppTokens
import com.yoesuv.tokencalculator.ui.theme.ctaBackground
import com.yoesuv.tokencalculator.ui.theme.ctaForeground
import com.yoesuv.tokencalculator.ui.theme.isDarkScheme
import com.yoesuv.tokencalculator.ui.theme.subtleForeground
import com.yoesuv.tokencalculator.ui.theme.subtleSurface

/**
 * Solid CTA (Vite `.usage-button`): inverted bg/fg pair from the palette,
 * small radius (3px ≈ 6dp), solid focus ring. Used for the primary actions:
 * Apply (usage sheet), Add model (calculator), Done (add-models).
 */
@Composable
fun CtaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    // Material 3 replaces the whole default when a caller passes
    // `contentPadding`; specifying only `vertical` therefore zeroes the
    // platform's 24 dp horizontal inset and lets the label run into the
    // button's own edge. Keep the vertical rhythm but carry the horizontal
    // padding explicitly, so a content-width CTA still reads as a button and
    // not as text painted onto the container.
    contentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
    shape: Shape = RoundedCornerShape(6.dp),
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        // The ring follows the button's own outline: a hardcoded radius would
        // leave keyboard focus pointing at a shape the CTA no longer is once a
        // caller passes its own `shape`.
        modifier = modifier.solidFocusRing(shape = shape, padding = 2.dp),
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.ctaBackground,
            contentColor = colors.ctaForeground,
            disabledContainerColor = colors.subtleSurface,
            disabledContentColor = colors.subtleForeground,
        ),
    ) {
        content()
    }
}

/**
 * Vite `box-shadow: 0 16px 40px` section shadow, driven by the palette token
 * (`#302a1710` light / `#00000059` dark). Applied to section roots (balance
 * section, usage sheet, model picker root) — the same places the Vite app
 * uses `shadows.section`. The blur/offset values are expressed in px to match
 * the CSS literal.
 */
@Composable
fun Modifier.sectionShadow(
    shape: Shape = RoundedCornerShape(14.dp),
): Modifier {
    // Read the APP's resolved scheme, not the OS theme: with the in-app toggle
    // in dark mode and the OS in light mode, `isSystemInDarkTheme()` returns
    // false and the section shadow silently stayed the light `#10302A17`,
    // which is invisible on a dark canvas.
    val dark = MaterialTheme.colorScheme.isDarkScheme
    val spec = AppTokens.sectionShadow.resolve(dark)
    return this.dropShadow(shape) {
        radius = spec.blur
        offset = Offset(0f, spec.offsetY)
        color = spec.color
    }
}
