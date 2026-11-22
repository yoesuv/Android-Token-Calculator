package com.yoesuv.tokencalculator.domain

import kotlin.math.roundToInt

/**
 * Part 02 — session editor for the usage mix, port of the Vite
 * `UsageCompositionDialog` draft state (`activeKey` + `basis`).
 *
 * Redistribution rule (product contract): moving one slider changes that share
 * and redistributes the remainder between the other two **using their
 * proportions at the start of that slider adjustment**, not the live draft.
 * The snapshot is taken when the adjusted key changes, so the outcome is
 * independent of how many change events a single drag fires, and a round trip
 * restores the starting mix exactly. One share is rounded, the other absorbs
 * the remainder, so the integer shares always total exactly 100. If the other
 * two shares were both zero, the remainder is split as evenly as possible.
 *
 * The editor is mutable session state owned by the screen ViewModel: opening
 * the sheet creates it seeded from the committed mix, Apply commits [mix],
 * dismissing the sheet drops it.
 */
class UsageMixEditor(initialMix: UsageMix) {

    enum class Key { CACHE, INPUT, OUTPUT }

    /** The draft mix; starts as a copy of the committed mix. */
    var mix: UsageMix = initialMix
        private set

    /** Which slider is currently being adjusted (null between drags). */
    var activeKey: Key? = null
        private set

    /** Snapshot of [mix] at the start of the current adjustment — the basis. */
    private var basis: UsageMix? = null

    fun value(key: Key): Int = share(mix, key)

    /**
     * Set [key] to [value] (clamped to 0..100) and redistribute the remainder
     * per the basis-snapshot rule. The result is derived only from the basis
     * and the dragged value, never from the pending draft.
     */
    fun changeMix(key: Key, value: Int) {
        val clamped = value.coerceIn(0, 100)
        if (activeKey != key) {
            activeKey = key
            basis = mix
        }
        // The branch above just made `activeKey == key` true, so the guard is
        // redundant here — this is simply "the snapshot for the current drag,
        // or the live mix if somehow there is none".
        val currentBasis = basis ?: mix

        // "The other two" in label order (cache, input, output).
        val (first, last) = othersOf(key)

        val basisFirst = share(currentBasis, first)
        val basisLast = share(currentBasis, last)
        val basisTotal = basisFirst + basisLast
        val targetRemaining = 100 - clamped
        val newFirst: Int
        val newLast: Int
        if (basisTotal == 0) {
            // Even split of the remainder; the first share absorbs the odd
            // digit (Vite: Math.round(target/2) / Math.floor(target/2)).
            newFirst = (targetRemaining / 2.0).roundToInt()
            newLast = targetRemaining - newFirst
        } else {
            newFirst = (targetRemaining * basisFirst / basisTotal.toDouble()).roundToInt()
            newLast = targetRemaining - newFirst
        }
        mix = UsageMix(
            cachePercent = if (key == Key.CACHE) clamped else if (first == Key.CACHE) newFirst else newLast,
            inputPercent = if (key == Key.INPUT) clamped else if (first == Key.INPUT) newFirst else newLast,
            outputPercent = if (key == Key.OUTPUT) clamped else if (first == Key.OUTPUT) newFirst else newLast,
        )
    }

    /** The user let go of the slider: drop the basis so the next drag re-snapshots. */
    fun finishChange() {
        activeKey = null
        basis = null
    }

    /** Restore exactly 65/25/10 and drop the basis (Vite dialog "Reset"). */
    fun reset() {
        activeKey = null
        basis = null
        mix = UsageMix.DEFAULT
    }

    private fun othersOf(key: Key): Pair<Key, Key> {
        val remaining = listOf(Key.CACHE, Key.INPUT, Key.OUTPUT).filter { it != key }
        return remaining[0] to remaining[1]
    }

    private fun share(mix: UsageMix, key: Key): Int = when (key) {
        Key.CACHE -> mix.cachePercent
        Key.INPUT -> mix.inputPercent
        Key.OUTPUT -> mix.outputPercent
    }
}
