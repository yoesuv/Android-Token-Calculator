package com.yoesuv.tokencalculator.ui.screens.calculator

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.HeightSizeClass
import com.yoesuv.tokencalculator.adaptive.WidthSizeClass

/**
 * The dialog stops widening here and reads as a dialog instead of a full-width
 * sheet (Part 07: "a maximum width … so sliders do not stretch across the
 * screen"). It is deliberately wider than the 600 dp two-column breakpoint plus
 * the editor gutters, so the landscape/Expanded dialog can actually use the
 * side-by-side Composition + Live preview layout instead of always stacking.
 */
private const val DIALOG_MAX_WIDTH_DP = 640

/** A short (landscape) stacked window gets the dialog once it is wide enough for two columns. */
private const val LANDSCAPE_DIALOG_MIN_WIDTH_DP = 480

/**
 * A half-opened foldable's usable region: the vertical band (dp, measured from
 * the top of the window) the editor must stay inside. Part 07 — "place the
 * dialog or sheet in the larger usable region and never across the hinge".
 */
data class UsageDialogBand(val topDp: Int, val bottomDp: Int)

/**
 * Resolves the band a tabletop editor must occupy, or null when the window is
 * not half-opened across a horizontal hinge (then the whole window is usable).
 *
 * Part 00 puts interactive controls on the flat lower panel, so the lower panel
 * wins whenever it is tall enough; otherwise the upper panel is used when it
 * is; otherwise the taller of the two, where the editor simply scrolls.
 */
fun usageCompositionDialogBand(windowInfo: AppWindowInfo): UsageDialogBand? {
    if (!windowInfo.isTabletop) return null
    val fold = windowInfo.fold ?: return null
    if (windowInfo.density <= 0f) return null

    val hingeTopDp = (fold.bounds.top / windowInfo.density).toInt()
    val hingeBottomDp = (fold.bounds.bottom / windowInfo.density).toInt()
    val upper = hingeTopDp
    val lower = windowInfo.heightDp - hingeBottomDp

    return when {
        lower >= USABLE_PANEL_DP -> UsageDialogBand(topDp = hingeBottomDp, bottomDp = windowInfo.heightDp)
        upper >= USABLE_PANEL_DP -> UsageDialogBand(topDp = 0, bottomDp = hingeTopDp)
        lower >= upper -> UsageDialogBand(topDp = hingeBottomDp, bottomDp = windowInfo.heightDp)
        else -> UsageDialogBand(topDp = 0, bottomDp = hingeTopDp)
    }
}

/**
 * Part 07 — pick the editor host from the window, never from a device model:
 * a half-opened horizontal hinge, Expanded width, and short-but-wide landscape
 * use the centered (or banded) dialog; everything else — folded cover,
 * Compact portrait — keeps the modal bottom sheet. Both hosts show the same
 * editor, so draft/committed/Apply rules and Back behaviour are unchanged.
 */
fun usageCompositionUsesDialog(windowInfo: AppWindowInfo): Boolean =
    usageCompositionDialogBand(windowInfo) != null ||
        windowInfo.sizeClass.widthSizeClass == WidthSizeClass.Expanded ||
        (
            windowInfo.isStacked &&
                windowInfo.sizeClass.heightSizeClass == HeightSizeClass.Compact &&
                windowInfo.widthDp >= LANDSCAPE_DIALOG_MIN_WIDTH_DP
            )

/**
 * The single container colour both editor hosts paint, so the editor never
 * changes colour when the window flips between the portrait/folded sheet and
 * the landscape/Expanded dialog.
 *
 * This is exactly what `ModalBottomSheet` already uses by default
 * (`BottomSheetDefaults.ContainerColor` = `surfaceContainerLow`, which this
 * theme maps to `cardSurface`: #FFFFFF in light, #2E2A25 in dark), pinned here
 * and passed explicitly to both hosts so neither can drift from the other.
 */
@Composable
internal fun usageEditorContainerColor(): Color =
    MaterialTheme.colorScheme.surfaceContainerLow

/**
 * Centered dialog host for the usage editor (landscape height-limited, Expanded
 * width, and tabletop). `usePlatformDefaultWidth = false` so the
 * [DIALOG_MAX_WIDTH_DP] cap governs, and system Back dismisses
 * (onDismissRequest = discard draft, never navigate away from the screen).
 *
 * Insets and the hinge are resolved in window coordinates: the dialog window
 * draws edge to edge (`decorFitsSystemWindows = false`), so the safe-drawing
 * insets are added inside the chosen [band] instead of shrinking the window
 * first. A band keeps the editor on one side of a half-opened hinge; without a
 * band the whole window is the band.
 *
 * Both axes are inset, not just the vertical one: with an edge-to-edge dialog
 * window the surface would otherwise slide under a landscape side cutout (a
 * punch-hole camera on the left or right edge), which the [DialogGutter] alone
 * does not clear.
 *
 * When the band is too short for the editor, the surface is height-capped and
 * the editor scrolls its card area while keeping Reset/Apply visible.
 */
@Composable
fun UsageCompositionDialogHost(
    band: UsageDialogBand?,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val safeVertical =
                WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical).asPaddingValues()
            val safeHorizontal =
                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
            val layoutDirection = LocalLayoutDirection.current
            // `maxHeight` is already a Dp: converting it to Int and back
            // truncated the fraction and shifted the bottom padding by a
            // sub-dp amount on every non-integer height.
            val bandTop = (band?.topDp ?: 0).dp
            val bandBottom = band?.bottomDp?.dp ?: maxHeight
            val top = bandTop + safeVertical.calculateTopPadding() + DialogGutter
            val bottom = (maxHeight - bandBottom) + safeVertical.calculateBottomPadding() + DialogGutter
            val start = DialogGutter + safeHorizontal.calculateStartPadding(layoutDirection)
            val end = DialogGutter + safeHorizontal.calculateEndPadding(layoutDirection)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = top, bottom = bottom, start = start, end = end),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = DIALOG_MAX_WIDTH_DP.dp)
                        .sizeIn(maxHeight = DIALOG_MAX_HEIGHT),
                    shape = MaterialTheme.shapes.large,
                    // Same colour the modal bottom sheet paints (see
                    // [usageEditorContainerColor]) — the old `color = surface`
                    // + `tonalElevation = 6.dp` pair was the bug: `Surface` only
                    // tints when the colour equals `surface`, but this theme
                    // inherits M3's `surfaceTint = primary`, so the dialog
                    // fill came out ~#F8E9EC pink in light and ~#392929
                    // mauve-brown in dark — a visibly different plane from the
                    // #FFFFFF / #2E2A25 portrait sheet.
                    color = usageEditorContainerColor(),
                    // Shadow instead of tint, so the dialog still reads as
                    // raised without altering its fill colour.
                    shadowElevation = 6.dp,
                ) {
                    content()
                }
            }
        }
    }
}

/** Gap between the dialog surface and the window edge / hinge band. */
private val DialogGutter = 24.dp

/** The editor is capped rather than allowed to grow past the visible area. */
private val DIALOG_MAX_HEIGHT = 560.dp

/**
 * Below this a tabletop panel cannot hold the editor without feeling cramped;
 * the taller panel is used instead when neither reaches it.
 */
private const val USABLE_PANEL_DP = 280
