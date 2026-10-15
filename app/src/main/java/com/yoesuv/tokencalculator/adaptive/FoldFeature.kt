package com.yoesuv.tokencalculator.adaptive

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
        /**
         * Maps a androidx.window.layout.FoldingFeature to this model.
         */
        fun from(f: androidx.window.layout.FoldingFeature): FoldFeature = FoldFeature(
            bounds = PixelBounds(
                left = f.bounds.left,
                top = f.bounds.top,
                right = f.bounds.right,
                bottom = f.bounds.bottom,
            ),
            orientation = when (f.orientation) {
                androidx.window.layout.FoldingFeature.Orientation.VERTICAL -> Orientation.VERTICAL
                androidx.window.layout.FoldingFeature.Orientation.HORIZONTAL -> Orientation.HORIZONTAL
                else -> Orientation.VERTICAL
            },
            isSeparating = f.isSeparating,
            state = when (f.state) {
                androidx.window.layout.FoldingFeature.State.FLAT -> State.FLAT
                androidx.window.layout.FoldingFeature.State.HALF_OPENED -> State.HALF_OPENED
                else -> State.FLAT
            },
            occlusionType = when (f.occlusionType) {
                androidx.window.layout.FoldingFeature.OcclusionType.NONE -> OcclusionType.NONE
                androidx.window.layout.FoldingFeature.OcclusionType.FULL -> OcclusionType.FULL
                else -> OcclusionType.FULL
            },
        )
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
