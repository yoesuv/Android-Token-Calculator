package com.yoesuv.tokencalculator.adaptive

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Part 00 "Foldable devices" layout rules, all in a 2x density world unless
 * noted (1 dp == 2 px).
 */
class AppLayoutResolverTest {

    private fun fold(
        bounds: PixelBounds,
        isSeparating: Boolean = true,
        orientation: FoldFeature.Orientation = FoldFeature.Orientation.VERTICAL,
        state: FoldFeature.State = FoldFeature.State.FLAT,
        occlusion: FoldFeature.OcclusionType = FoldFeature.OcclusionType.FULL,
    ) = FoldFeature(bounds, isSeparating, orientation, state, occlusion)

    @Test
    fun `folded cover - no usable fold - stacked`() {
        // Typical folded cover: 400x800 dp, a vertical hinge is present but the
        // device is treated as a narrow phone (width < 600 dp).
        val plan = AppLayoutResolver.resolve(400, 800, 800, 1600, 2f, null)
        assertEquals(AppLayoutMode.Stacked, plan.mode)
    }

    @Test
    fun `unfolded medium width - two pane with centered split`() {
        // Unfolded 1280x800 dp, no fold feature reported (flat).
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, null)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(640, plan.splitDp)
    }

    @Test
    fun `two pane split aligns to a fully occluding vertical hinge`() {
        // 1280 dp wide window (2560 px), hinge occluding band at x=1200..1300 px
        // -> hinge center 1250 px -> 625 dp; not exactly half because the hinge
        // is off-center.
        val hinge = fold(bounds = PixelBounds(1200, 0, 1300, 1600))
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, hinge)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(625, plan.splitDp)
    }

    @Test
    fun `two pane falls back to stacked when a pane would be too narrow`() {
        // 700 dp wide but the hinge sits at 250 dp -> left pane 250 < 280.
        val hinge = fold(bounds = PixelBounds(500, 0, 500, 1600)) // zero-width band, center 500px=250dp
        val plan = AppLayoutResolver.resolve(700, 500, 1400, 1000, 2f, hinge)
        assertEquals(AppLayoutMode.Stacked, plan.mode)
    }

    @Test
    fun `non occluding hinge does not force the split`() {
        // Hinge present but NONE occlusion -> split stays at half width.
        val hinge = fold(
            bounds = PixelBounds(500, 0, 500, 1600),
            occlusion = FoldFeature.OcclusionType.NONE,
        )
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, hinge)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(640, plan.splitDp)
    }

    @Test
    fun `tabletop - half opened horizontal hinge - cards above controls below`() {
        // 1280x800 dp (2560x1600 px), horizontal hinge band top=700px bottom=740px
        // -> upper panel 350 dp, lower panel (1600-740)/2 = 430 dp, both >= 240.
        val hinge = fold(
            bounds = PixelBounds(0, 700, 2560, 740),
            orientation = FoldFeature.Orientation.HORIZONTAL,
            state = FoldFeature.State.HALF_OPENED,
        )
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, hinge)
        assertEquals(AppLayoutMode.Tabletop, plan.mode)
        assertEquals(350, plan.tableSplitDp)
    }

    @Test
    fun `tabletop falls back to stacked when a panel is too short`() {
        // Hinge near the top: upper panel only 100 dp < 240.
        val hinge = fold(
            bounds = PixelBounds(0, 200, 2560, 240),
            orientation = FoldFeature.Orientation.HORIZONTAL,
            state = FoldFeature.State.HALF_OPENED,
        )
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, hinge)
        assertEquals(AppLayoutMode.Stacked, plan.mode)
    }

    @Test
    fun `half opened vertical hinge - stacked fallback`() {
        // Book-style half-opened: Part 00 defines no single usable region.
        val hinge = fold(
            bounds = PixelBounds(1200, 0, 1300, 1600),
            orientation = FoldFeature.Orientation.VERTICAL,
            state = FoldFeature.State.HALF_OPENED,
        )
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, hinge)
        assertEquals(AppLayoutMode.Stacked, plan.mode)
    }

    @Test
    fun `zero density is treated as stacked`() {
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 0f, null)
        assertEquals(AppLayoutMode.Stacked, plan.mode)
    }

    @Test
    fun `flat horizontal hinge is just a seam - two pane across it`() {
        // FLAT horizontal hinge: unfolded, wide window -> normal two pane.
        val hinge = fold(
            bounds = PixelBounds(0, 800, 2560, 820),
            orientation = FoldFeature.Orientation.HORIZONTAL,
            state = FoldFeature.State.FLAT,
        )
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, hinge)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(640, plan.splitDp)
    }
}
