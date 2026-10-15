package com.yoesuv.tokencalculator.adaptive

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Part 00 size-class thresholds:
 * Width:  Compact < 600 dp, Medium 600-839 dp, Expanded >= 840 dp.
 * Height: Compact < 480 dp, Medium 480-899 dp, Expanded >= 900 dp.
 */
class WindowSizeClassTest {

    @Test
    fun `width boundaries map to the documented classes`() {
        assertEquals(WidthSizeClass.Compact, WindowSizeClass.widthClass(0))
        assertEquals(WidthSizeClass.Compact, WindowSizeClass.widthClass(599))
        assertEquals(WidthSizeClass.Medium, WindowSizeClass.widthClass(600))
        assertEquals(WidthSizeClass.Medium, WindowSizeClass.widthClass(839))
        assertEquals(WidthSizeClass.Expanded, WindowSizeClass.widthClass(840))
        assertEquals(WidthSizeClass.Expanded, WindowSizeClass.widthClass(2000))
    }

    @Test
    fun `height boundaries map to the documented classes`() {
        assertEquals(HeightSizeClass.Compact, WindowSizeClass.heightClass(0))
        assertEquals(HeightSizeClass.Compact, WindowSizeClass.heightClass(479))
        assertEquals(HeightSizeClass.Medium, WindowSizeClass.heightClass(480))
        assertEquals(HeightSizeClass.Medium, WindowSizeClass.heightClass(899))
        assertEquals(HeightSizeClass.Expanded, WindowSizeClass.heightClass(900))
        assertEquals(HeightSizeClass.Expanded, WindowSizeClass.heightClass(1500))
    }

    @Test
    fun `fromDp combines both axes`() {
        // Folded cover of a large foldable: ~400x800 dp -> Compact width, Medium height.
        assertEquals(
            WindowSizeClass(WidthSizeClass.Compact, HeightSizeClass.Medium),
            WindowSizeClass.fromDp(400, 800),
        )
        // Unfolded large foldable: ~1280x800 dp -> Expanded width, Medium height.
        assertEquals(
            WindowSizeClass(WidthSizeClass.Expanded, HeightSizeClass.Medium),
            WindowSizeClass.fromDp(1280, 800),
        )
        // Landscape phone: ~900x400 dp -> Expanded width, Compact height.
        assertEquals(
            WindowSizeClass(WidthSizeClass.Expanded, HeightSizeClass.Compact),
            WindowSizeClass.fromDp(900, 400),
        )
    }
}
