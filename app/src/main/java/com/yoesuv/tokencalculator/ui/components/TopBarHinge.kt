package com.yoesuv.tokencalculator.ui.components

import com.yoesuv.tokencalculator.adaptive.FoldFeature

/**
 * A fully occluding vertical hinge, expressed in the top bar's own coordinate
 * space (dp, relative to the bar's content box).
 *
 * @param startDp x where the hinge starts, measured from the bar's left content edge.
 * @param widthDp hinge width; no control may be drawn inside it.
 */
data class TopBarHingeGap(val startDp: Int, val widthDp: Int) {
    val endDp: Int get() = startDp + widthDp

    /**
     * Rebase the left-based hinge bounds into RTL content space, where the
     * visual start edge is the right edge of the row. Both segments keep their
     * physical width; only their positions within the row are mirrored.
     */
    fun mirrored(contentWidthDp: Int): TopBarHingeGap = TopBarHingeGap(
        startDp = (contentWidthDp - endDp).coerceAtLeast(0),
        widthDp = widthDp,
    )
}

/**
 * Part 00: "Treat a fully occluding hinge as a no-go zone: no text fields,
 * sliders, buttons, or other focusable controls across it."
 *
 * The top bar honours that by splitting its single row into a title segment left
 * of the hinge and an actions segment right of it, with an empty gap between.
 * Pure and unit-testable so the split math never depends on a device.
 */
object TopBarHinge {

    /** Below this a segment is too narrow to hold the title or the actions. */
    const val MIN_SEGMENT_DP = 120

    /**
     * @param fold observed fold feature (null on non-foldables and when flat).
     * @param density px per dp.
     * @param contentWidthDp width of the bar's content box (window width minus
     *   horizontal insets).
     * @param contentLeftInsetDp left inset already applied by the bar, so hinge
     *   bounds (window space) can be rebased to content space.
     * @return the gap to keep clear, or null when the bar should render as one
     *   uninterrupted row.
     */
    fun gap(
        fold: FoldFeature?,
        density: Float,
        contentWidthDp: Int,
        contentLeftInsetDp: Int,
    ): TopBarHingeGap? {
        if (fold == null || density <= 0f || contentWidthDp <= 0) return null
        if (!fold.isSeparating || !fold.isVertical || !fold.isFullyOccluding) return null

        val leftDp = (fold.bounds.left / density).toInt() - contentLeftInsetDp
        val rightDp = (fold.bounds.right / density).toInt() - contentLeftInsetDp

        // Hinge entirely outside the visible bar: nothing to dodge.
        if (rightDp <= 0 || leftDp >= contentWidthDp) return null

        val start = leftDp.coerceAtLeast(0)
        val end = rightDp.coerceAtMost(contentWidthDp)
        if (end <= start) return null

        // Both segments must still be usable, otherwise fall back to one row
        // (the hinge is a thin seam at that point and splitting would only
        // squeeze the title or the actions into clipping).
        if (start < MIN_SEGMENT_DP || contentWidthDp - end < MIN_SEGMENT_DP) return null

        return TopBarHingeGap(startDp = start, widthDp = end - start)
    }
}
