package com.yoesuv.tokencalculator.ui.components

import com.yoesuv.tokencalculator.adaptive.FoldFeature
import com.yoesuv.tokencalculator.adaptive.PixelBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Hinge-avoidance math for the top bar. All cases use a 2x density world unless
 * noted, so 1 dp == 2 px.
 */
class TopBarHingeTest {

    private fun fold(
        bounds: PixelBounds,
        isSeparating: Boolean = true,
        orientation: FoldFeature.Orientation = FoldFeature.Orientation.VERTICAL,
        state: FoldFeature.State = FoldFeature.State.FLAT,
        occlusion: FoldFeature.OcclusionType = FoldFeature.OcclusionType.FULL,
    ) = FoldFeature(bounds, isSeparating, orientation, state, occlusion)

    @Test
    fun `no fold means one uninterrupted row`() {
        assertNull(TopBarHinge.gap(null, 2f, contentWidthDp = 400, contentLeftInsetDp = 0))
    }

    @Test
    fun `flat non-occluding vertical hinge is just a seam`() {
        val f = fold(
            PixelBounds(left = 400, top = 0, right = 404, bottom = 1600),
            state = FoldFeature.State.FLAT,
            occlusion = FoldFeature.OcclusionType.NONE,
        )
        assertNull(TopBarHinge.gap(f, 2f, contentWidthDp = 400, contentLeftInsetDp = 0))
    }

    @Test
    fun `half-opened horizontal hinge does not split the top bar`() {
        val f = fold(
            PixelBounds(left = 0, top = 900, right = 1600, bottom = 904),
            orientation = FoldFeature.Orientation.HORIZONTAL,
            state = FoldFeature.State.HALF_OPENED,
        )
        assertNull(TopBarHinge.gap(f, 2f, contentWidthDp = 400, contentLeftInsetDp = 0))
    }

    @Test
    fun `fully occluding vertical hinge becomes a gap`() {
        // Unfolded 800 dp wide window (1600 px), hinge at 796..804 px -> 398..402 dp.
        val f = fold(PixelBounds(left = 796, top = 0, right = 804, bottom = 1600))
        val gap = TopBarHinge.gap(f, 2f, contentWidthDp = 800, contentLeftInsetDp = 0)
        assertEquals(TopBarHingeGap(startDp = 398, widthDp = 4), gap)
    }

    @Test
    fun `left inset and bar padding are subtracted from hinge bounds`() {
        // Same hinge, but the bar content starts 16 dp in from the window edge.
        val f = fold(PixelBounds(left = 796, top = 0, right = 804, bottom = 1600))
        val gap = TopBarHinge.gap(f, 2f, contentWidthDp = 784, contentLeftInsetDp = 16)
        assertEquals(TopBarHingeGap(startDp = 382, widthDp = 4), gap)
    }

    @Test
    fun `hinge outside the visible bar is ignored`() {
        val f = fold(PixelBounds(left = 2000, top = 0, right = 2010, bottom = 1600))
        assertNull(TopBarHinge.gap(f, 2f, contentWidthDp = 400, contentLeftInsetDp = 0))
    }

    @Test
    fun `segments narrower than the minimum fall back to one row`() {
        // Hinge 40 dp from the left edge: the title segment would be unusable.
        val f = fold(PixelBounds(left = 80, top = 0, right = 84, bottom = 1600))
        assertNull(TopBarHinge.gap(f, 2f, contentWidthDp = 800, contentLeftInsetDp = 0))
    }

    @Test
    fun `mirroring a gap preserves its width and segment sizes`() {
        val gap = TopBarHingeGap(startDp = 382, widthDp = 4)
        // The raw gap sits 382 dp from the left edge of an 800 dp row; in RTL
        // the same no-go band starts 800 - 386 = 414 dp from the visual start.
        val mirrored = gap.mirrored(800)
        assertEquals(TopBarHingeGap(startDp = 414, widthDp = 4), mirrored)
        assertEquals(382, 800 - mirrored.endDp)
    }

    @Test
    fun `a degenerate density never divides by zero`() {
        val f = fold(PixelBounds(left = 796, top = 0, right = 804, bottom = 1600))
        assertNull(TopBarHinge.gap(f, 0f, contentWidthDp = 800, contentLeftInsetDp = 0))
    }
}
