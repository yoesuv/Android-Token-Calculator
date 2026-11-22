package com.yoesuv.tokencalculator.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        // The lower panel must begin below the hinge band, not at its top edge.
        assertEquals(20, plan.tableHingeHeightDp)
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

    @Test
    fun `landscape phone - narrow controls pane so the grid keeps two columns`() {
        // 842x393 dp landscape phone (Part 06 asks for "usually two columns"):
        // at a half split each pane is 421 dp and the grid would still fit only
        // one 260 dp card. The controls pane narrows to 36% (303 dp) so the grid
        // keeps 539 dp -> two columns.
        val plan = AppLayoutResolver.resolve(842, 393, 1684, 786, 2f, null)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(303, plan.splitDp)
    }

    @Test
    fun `landscape phone keeps the narrow split instead of falling back to stacked`() {
        // 640 dp wide landscape: 36% would be 230 dp for the controls pane, so
        // the MIN_PANE_WIDTH_DP clamp (280) wins and both panes stay usable.
        val plan = AppLayoutResolver.resolve(640, 360, 1280, 720, 2f, null)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(280, plan.splitDp)
    }

    @Test
    fun `landscape tablet caps the controls pane at 360 dp`() {
        // Expanded landscape: 36% of 1280 = 460 dp, capped at 360 so the grid
        // gets the rest for three columns.
        val plan = AppLayoutResolver.resolve(1280, 420, 2560, 840, 2f, null)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(360, plan.splitDp)
    }

    @Test
    fun `tall windows keep the half split`() {
        // Unfolded 1280x800 dp: height is Medium, so the wide controls pane the
        // portrait-unfolded layout already used is unchanged.
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, null)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(640, plan.splitDp)
    }

    @Test
    fun `controls pane width stays inside its bounds`() {
        assertEquals(280, AppLayoutResolver.controlsPaneWidthDp(400))
        assertEquals(300, AppLayoutResolver.controlsPaneWidthDp(834))
        assertEquals(360, AppLayoutResolver.controlsPaneWidthDp(1600))
    }

    @Test
    fun `a landscape phone has no room for a details pane`() {
        // 914x411 dp (a 2400x1080 px phone on its side) is wide enough in
        // principle but only ~150 dp tall below the picker header, so the pane
        // is refused and the screen keeps the modal sheet (Part 08).
        val plan = AppLayoutResolver.resolve(914, 411, 2400, 1080, 2.625f, null)
        assertEquals(AppLayoutMode.TwoPane, plan.mode)
        assertEquals(329, plan.splitDp)
        assertEquals(0, plan.detailsWidthDp)
    }

    @Test
    fun `a details pane needs height as well as width`() {
        // Same 1280 dp width, three heights: the pane appears only once the
        // content below the header is tall enough to be readable.
        assertEquals(0, AppLayoutResolver.resolve(1280, 420, 2560, 840, 2f, null).detailsWidthDp)
        assertEquals(0, AppLayoutResolver.resolve(1280, 480, 2560, 960, 2f, null).detailsWidthDp)
        assertEquals(360, AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, null).detailsWidthDp)
    }

    @Test
    fun `details pane never squeezes the list below one column`() {
        // Either the plan carries no details pane, or both panes stay usable.
        for (width in 600..1600 step 10) {
            for (height in listOf(411, 900)) {
                val plan = AppLayoutResolver.resolve(width, height, width * 2, height * 2, 2f, null)
                if (plan.mode != AppLayoutMode.TwoPane) continue
                val listWidth = width - plan.splitDp - plan.detailsWidthDp
                assertTrue(
                    "${width}x$height: list pane $listWidth dp too narrow",
                    listWidth >= AppLayoutResolver.MIN_PANE_WIDTH_DP,
                )
                if (plan.detailsWidthDp > 0) {
                    assertTrue(
                        "${width}x$height: details pane too narrow",
                        plan.detailsWidthDp >= AppLayoutResolver.MIN_DETAILS_WIDTH_DP,
                    )
                    assertTrue(
                        "${width}x$height: details pane only for tall windows",
                        height >= 700,
                    )
                }
            }
        }
    }

    @Test
    fun `a narrow two-pane window falls back to the details sheet`() {
        // 842 dp is the common landscape-phone width: three panes do not fit, so
        // the details pane is dropped and the screen uses the modal sheet.
        val phone = AppLayoutResolver.resolve(842, 411, 2212, 1080, 2.625f, null)
        assertEquals(AppLayoutMode.TwoPane, phone.mode)
        assertEquals(0, phone.detailsWidthDp)
        // The same width with a tall window keeps the half split, which leaves
        // even less room: still no details pane.
        assertEquals(0, AppLayoutResolver.resolve(842, 900, 1684, 1800, 2f, null).detailsWidthDp)
    }

    @Test
    fun `wide unfolded windows can afford a details pane`() {
        val plan = AppLayoutResolver.resolve(1280, 800, 2560, 1600, 2f, null)
        assertEquals(640, plan.splitDp)
        assertEquals(360, plan.detailsWidthDp)
        assertEquals(1280 - 640 - 360, 280)
    }

    @Test
    fun `stacked and tabletop plans carry no details width`() {
        assertEquals(0, AppLayoutResolver.resolve(400, 800, 800, 1600, 2f, null).detailsWidthDp)
        val hinge = fold(PixelBounds(0, 400, 1600, 460), orientation = FoldFeature.Orientation.HORIZONTAL, state = FoldFeature.State.HALF_OPENED)
        assertEquals(0, AppLayoutResolver.resolve(800, 900, 1600, 1800, 2f, hinge).detailsWidthDp)
    }
}
