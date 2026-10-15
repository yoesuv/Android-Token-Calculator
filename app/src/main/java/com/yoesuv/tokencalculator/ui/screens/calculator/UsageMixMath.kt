package com.yoesuv.tokencalculator.ui.screens.calculator

/**
 * Pure usage-mix redistribution (Part 07): the three sliders always sum to
 * 100. Moving one slider scales the other two proportionally to the remaining
 * budget; the last one absorbs the rounding remainder so the total is exact.
 *
 * Kept out of composables so it is unit-testable and reusable (landscape
 * dialog, foldable variants) — the exact same rules apply everywhere.
 */
object UsageMixMath {
    enum class Key { CACHE, INPUT, OUTPUT }

    fun value(mix: UsageMix, key: Key): Int = when (key) {
        Key.CACHE -> mix.cachePercent
        Key.INPUT -> mix.inputPercent
        Key.OUTPUT -> mix.outputPercent
    }

    fun set(mix: UsageMix, key: Key, value: Int): UsageMix = when (key) {
        Key.CACHE -> mix.copy(cachePercent = value)
        Key.INPUT -> mix.copy(inputPercent = value)
        Key.OUTPUT -> mix.copy(outputPercent = value)
    }

    /** Returns [mix] with [key] clamped to [0, 100] and the rest redistributed proportionally. */
    fun redistribute(mix: UsageMix, key: Key, newValue: Int): UsageMix {
        val clamped = newValue.coerceIn(0, 100)
        val others = listOf(
            Key.entries.first { it != key },
            Key.entries.last { it != key },
        )
        val (a, b) = others
        val oldA = value(mix, a)
        val oldB = value(mix, b)
        val rest = 100 - clamped
        val newA: Int = if (oldA + oldB == 0) 0 else (oldA * rest / (oldA + oldB))
        val newB = rest - newA
        return when (key) {
            Key.CACHE -> UsageMix(clamped, newA, newB)
            Key.INPUT -> UsageMix(newA, clamped, newB)
            Key.OUTPUT -> UsageMix(newA, newB, clamped)
        }
    }
}
