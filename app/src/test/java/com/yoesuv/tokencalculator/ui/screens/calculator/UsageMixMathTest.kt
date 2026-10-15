package com.yoesuv.tokencalculator.ui.screens.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Part 07 usage-mix rules: the three values always sum to 100, and moving one
 * slider scales the other two proportionally to the remaining budget.
 */
class UsageMixMathTest {

    @Test
    fun `moving cache scales input and output proportionally`() {
        // Default 65/25/10. Cache -> 50 leaves 50 to split 25:10 => 35:15.
        val mix = UsageMixMath.redistribute(UsageMix.DEFAULT, UsageMixMath.Key.CACHE, 50)
        assertEquals(UsageMix(50, 35, 15), mix)
        assertEquals(100, mix.totalPercent)
    }

    @Test
    fun `moving input keeps the same proportional split`() {
        // Default 65/25/10. Input -> 80 leaves 20 to split 65:10 => 17:3.
        val mix = UsageMixMath.redistribute(UsageMix.DEFAULT, UsageMixMath.Key.INPUT, 80)
        assertEquals(UsageMix(17, 80, 3), mix)
        assertEquals(100, mix.totalPercent)
    }

    @Test
    fun `moving output to a low value scales the others up`() {
        // 10/40/50, output -> 10 leaves 90 to split 10:40 => 18:72.
        val mix = UsageMixMath.redistribute(UsageMix(10, 40, 50), UsageMixMath.Key.OUTPUT, 10)
        assertEquals(UsageMix(18, 72, 10), mix)
        assertEquals(100, mix.totalPercent)
    }

    @Test
    fun `value above 100 is clamped and the rest collapses`() {
        val mix = UsageMixMath.redistribute(UsageMix.DEFAULT, UsageMixMath.Key.INPUT, 150)
        assertEquals(UsageMix(0, 100, 0), mix)
        assertEquals(100, mix.totalPercent)
    }

    @Test
    fun `value below zero is clamped to zero`() {
        val mix = UsageMixMath.redistribute(UsageMix.DEFAULT, UsageMixMath.Key.OUTPUT, -5)
        assertEquals(100, mix.totalPercent)
        assertEquals(0, mix.outputPercent)
        // 65:25 -> 78:22 (65*100/90=72.22? no: 65*100/90 = 72, 100-72=28)
        assertEquals(UsageMix(72, 28, 0), mix)
    }

    @Test
    fun `when the other two are both zero the remainder goes to the second`() {
        // 100/0/0, cache -> 50: nothing to scale, remainder 50 lands on output (newB).
        val mix = UsageMixMath.redistribute(UsageMix(100, 0, 0), UsageMixMath.Key.CACHE, 50)
        assertEquals(UsageMix(50, 0, 50), mix)
        assertEquals(100, mix.totalPercent)
    }

    @Test
    fun `total stays 100 across the full slider range`() {
        for (v in 0..100) {
            val mix = UsageMixMath.redistribute(UsageMix.DEFAULT, UsageMixMath.Key.CACHE, v)
            assertEquals("value=$v", 100, mix.totalPercent)
            assertEquals("value=$v", v.coerceIn(0, 100), mix.cachePercent)
        }
    }
}
