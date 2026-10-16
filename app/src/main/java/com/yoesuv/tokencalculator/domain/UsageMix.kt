package com.yoesuv.tokencalculator.domain

/**
 * Part 02 — usage mix: integer percent shares of a processed token stream
 * (cache reads, fresh input, output). The committed initial mix is
 * 65% cache read, 25% input, 10% output; slider editing always keeps the
 * total at exactly 100 (see [UsageMixEditor]).
 *
 * Pure domain type — no Android, no UI. The sliders cannot build a mix with a
 * different total, but the validity check below keeps a hand-made mix from
 * flowing into coverage math.
 */
data class UsageMix(
    val cachePercent: Int,
    val inputPercent: Int,
    val outputPercent: Int,
) {
    val totalPercent: Int get() = cachePercent + inputPercent + outputPercent

    /** Every share non-negative and the total positive (an all-zero mix is meaningless). */
    val isValid: Boolean get() = totalPercent > 0 &&
        cachePercent >= 0 && inputPercent >= 0 && outputPercent >= 0

    companion object {
        val DEFAULT = UsageMix(cachePercent = 65, inputPercent = 25, outputPercent = 10)
    }
}
