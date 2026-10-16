package com.yoesuv.tokencalculator.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Part 02 redistribution rules: the three values always sum to 100, and moving
 * one slider redistributes the remainder using the other two shares'
 * proportions **at the start of that slider adjustment** (basis snapshot).
 */
class UsageMixEditorTest {

    private fun edit(mix: UsageMix = UsageMix.DEFAULT): UsageMixEditor = UsageMixEditor(mix)

    @Test
    fun `moving cache scales input and output proportionally`() {
        // Default 65/25/10. Cache -> 50 leaves 50 to split 25:10 => round(50*25/35)=36 : 14.
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.CACHE, 50)
        assertEquals(UsageMix(50, 36, 14), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `moving input keeps the same proportional split`() {
        // Default 65/25/10. Input -> 80 leaves 20 to split 65:10 => round(20*65/75)=17 : 3.
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.INPUT, 80)
        assertEquals(UsageMix(17, 80, 3), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `moving output to a low value scales the others up`() {
        // 10/40/50, output -> 10 leaves 90 to split 10:40 => round(90*10/50)=18 : 72.
        val editor = edit(UsageMix(10, 40, 50))
        editor.changeMix(UsageMixEditor.Key.OUTPUT, 10)
        assertEquals(UsageMix(18, 72, 10), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `value above 100 is clamped and the rest collapses`() {
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.INPUT, 150)
        assertEquals(UsageMix(0, 100, 0), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `value below zero is clamped to zero`() {
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.OUTPUT, -5)
        // 65:25 => round(100*65/90)=72 : 28.
        assertEquals(UsageMix(72, 28, 0), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `when the other two are both zero the remainder is split evenly`() {
        // 100/0/0, cache -> 50: nothing to scale, remainder 50 splits 25/25.
        val editor = edit(UsageMix(100, 0, 0))
        editor.changeMix(UsageMixEditor.Key.CACHE, 50)
        assertEquals(UsageMix(50, 25, 25), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `odd remainder of an even split goes to the first share`() {
        // 100/0/0, cache -> 51: remainder 49 => round(24.5)=25 : 24.
        val editor = edit(UsageMix(100, 0, 0))
        editor.changeMix(UsageMixEditor.Key.CACHE, 51)
        assertEquals(UsageMix(51, 25, 24), editor.mix)
        assertEquals(100, editor.mix.totalPercent)
    }

    @Test
    fun `a single drag is independent of how many change events it fires`() {
        // Vite reference: 0 in one jump vs stepped from 65/25/10 must agree.
        val jump = edit()
        jump.changeMix(UsageMixEditor.Key.INPUT, 0)

        val stepped = edit()
        stepped.changeMix(UsageMixEditor.Key.INPUT, 90)
        stepped.changeMix(UsageMixEditor.Key.INPUT, 70)
        stepped.changeMix(UsageMixEditor.Key.INPUT, 0)

        assertEquals(jump.mix, stepped.mix)
        assertEquals(UsageMix(87, 0, 13), jump.mix)
    }

    @Test
    fun `a round trip restores the starting mix exactly`() {
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.CACHE, 40)
        editor.changeMix(UsageMixEditor.Key.CACHE, 65)
        assertEquals(UsageMix.DEFAULT, editor.mix)
    }

    @Test
    fun `finishChange drops the basis so the next drag re-snapshots`() {
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.CACHE, 80) // 80/14/6
        editor.finishChange()
        editor.changeMix(UsageMixEditor.Key.CACHE, 60)
        // New basis is 80/14/6: remainder 40 split 14:6 => round(40*14/20)=28 : 12.
        assertEquals(UsageMix(60, 28, 12), editor.mix)
    }

    @Test
    fun `reset restores exactly 65-25-10 and the next drag re-snapshots`() {
        val editor = edit()
        editor.changeMix(UsageMixEditor.Key.OUTPUT, 90)
        editor.reset()
        assertEquals(UsageMix.DEFAULT, editor.mix)
        editor.changeMix(UsageMixEditor.Key.CACHE, 50)
        assertEquals(UsageMix(50, 36, 14), editor.mix)
    }

    @Test
    fun `total stays 100 across the full slider range`() {
        for (v in 0..100) {
            val editor = edit()
            editor.changeMix(UsageMixEditor.Key.CACHE, v)
            assertEquals("value=$v", 100, editor.mix.totalPercent)
            assertEquals("value=$v", v, editor.mix.cachePercent)
        }
    }

    @Test
    fun `editor is seeded from the committed mix`() {
        val editor = edit(UsageMix(20, 50, 30))
        assertEquals(UsageMix(20, 50, 30), editor.mix)
    }
}
