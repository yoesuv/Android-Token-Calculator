package com.yoesuv.tokencalculator.adaptive

import android.util.Log

/**
 * Fold state model per Part 00: hinge bounds, orientation (vertical or
 * horizontal), state (FLAT or HALF_OPENED), and occlusion (NONE or FULL).
 *
 * Modeled after androidx.window.layout.FoldingFeature but with plain values so
 * the layout-resolution logic stays pure and unit-testable.
 */
data class FoldFeature(
    /** Hinge bounds in window/pixel space (same space as [AppWindowMetrics.boundsPx]). */
    val bounds: PixelBounds,
    val isSeparating: Boolean,
    val orientation: Orientation,
    val state: State,
    val occlusionType: OcclusionType,
) {
    enum class Orientation { VERTICAL, HORIZONTAL }
    enum class State { FLAT, HALF_OPENED }
    enum class OcclusionType { NONE, FULL }

    /** Vertical hinge (left/right fold): splits the window into left and right panels. */
    val isVertical: Boolean get() = orientation == Orientation.VERTICAL

    /** Horizontal hinge (top/bottom fold): splits the window into upper and lower panels. */
    val isHorizontal: Boolean get() = orientation == Orientation.HORIZONTAL

    val isHalfOpened: Boolean get() = state == State.HALF_OPENED

    val isFullyOccluding: Boolean get() = occlusionType == OcclusionType.FULL

    companion object {
        private const val TAG = "FoldFeature"

        /**
         * Maps a androidx.window.layout.FoldingFeature to this model.
         *
         * The library's [Orientation], [State] and [OcclusionType] are plain
         * classes rather than Kotlin enums (private constructors plus static
         * instances), so the `when`s cannot be checked for exhaustiveness and
         * the `else` branches are required to compile. They are unreachable
         * with today's constants; the log below makes a future added constant
         * fail loudly instead of silently selecting a guessed layout.
         */
        fun from(f: androidx.window.layout.FoldingFeature): FoldFeature {
            val knownOrientation = when (f.orientation) {
                androidx.window.layout.FoldingFeature.Orientation.VERTICAL -> Orientation.VERTICAL
                androidx.window.layout.FoldingFeature.Orientation.HORIZONTAL -> Orientation.HORIZONTAL
                else -> {
                    // A vertical hinge keeps the panels side-by-side, which is
                    // what the resolver falls back to for an unknown split.
                    Log.w(TAG, "Unknown fold orientation: ${f.orientation}, assuming VERTICAL")
                    Orientation.VERTICAL
                }
            }
            val knownState = when (f.state) {
                androidx.window.layout.FoldingFeature.State.FLAT -> State.FLAT
                androidx.window.layout.FoldingFeature.State.HALF_OPENED -> State.HALF_OPENED
                else -> {
                    Log.w(TAG, "Unknown fold state: ${f.state}, assuming FLAT")
                    State.FLAT
                }
            }
            val knownOcclusion = when (f.occlusionType) {
                androidx.window.layout.FoldingFeature.OcclusionType.NONE -> OcclusionType.NONE
                androidx.window.layout.FoldingFeature.OcclusionType.FULL -> OcclusionType.FULL
                else -> {
                    // Conservative on purpose: assuming a hinge occludes is
                    // safer than drawing content underneath it.
                    Log.w(TAG, "Unknown fold occlusion: ${f.occlusionType}, assuming FULL")
                    OcclusionType.FULL
                }
            }
            return FoldFeature(
                bounds = PixelBounds(
                    left = f.bounds.left,
                    top = f.bounds.top,
                    right = f.bounds.right,
                    bottom = f.bounds.bottom,
                ),
                orientation = knownOrientation,
                isSeparating = f.isSeparating,
                state = knownState,
                occlusionType = knownOcclusion,
            )
        }
    }
}

/** Plain-rectangle bounds in pixels. */
data class PixelBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
    val isEmpty: Boolean get() = width <= 0 || height <= 0
}

/** Window metrics in pixels and density, mirroring androidx.window.layout.WindowMetrics. */
data class AppWindowMetrics(
    val boundsPx: PixelBounds,
    val density: Float,
) {
    val widthDp: Int get() = (boundsPx.width / density).toInt()
    val heightDp: Int get() = (boundsPx.height / density).toInt()
    val widthPx: Int get() = boundsPx.width
    val heightPx: Int get() = boundsPx.height

    companion object {
        fun from(m: androidx.window.layout.WindowMetrics): AppWindowMetrics = AppWindowMetrics(
            boundsPx = PixelBounds(m.bounds.left, m.bounds.top, m.bounds.right, m.bounds.bottom),
            density = m.density,
        )
    }
}
