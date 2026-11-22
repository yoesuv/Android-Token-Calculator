package com.yoesuv.tokencalculator.domain

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Part 04 — catalog date formatting, port of the Vite `src/lib/formatDate.ts`.
 *
 * Dates the catalog publishes are entered by the publisher in `Asia/Jakarta`
 * (the backend region is `asia-southeast2`), so a calendar date arrives as
 * midnight Jakarta — `17:00 UTC` the previous day — and the *catalog* date is
 * the calendar day the publisher wrote. Format in that fixed publisher
 * calendar zone, never the viewer's: every reader sees the same string.
 */
object CatalogDateFormat {

    /** The publisher calendar date zone (Vite `PUBLISHER_TIME_ZONE`). */
    val PUBLISHER_TIME_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    /** Fixed `en-GB` long date — `30 January 2026` — independent of device locale. */
    private val FORMATTER: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

    /**
     * Instants beyond these bounds cannot be built: `Instant.ofEpochSecond`
     * rejects them, and `Double.toLong()` first saturates an out-of-range
     * double onto [Long.MAX_VALUE], so `isFinite()` alone is not a usable
     * guard. Values mirror `Instant.MIN/MAX.epochSecond`; written as literals
     * rather than read off `Instant` so the bound holds on every desugared
     * API level the app supports.
     */
    private const val MIN_EPOCH_SECOND = -31_557_014_167_219_200.0
    private const val MAX_EPOCH_SECOND = 31_556_889_864_403_199.0

    /**
     * True when [timestamp] is a *displayable* catalog timestamp (Vite
     * `isDisplayableTimestamp`): a real, finite `_seconds` field that also
     * lands inside the representable [Instant] range.
     *
     * The range check belongs here, not in [format]: the two are a contract,
     * and a value this reports as displayable must never make [format] throw.
     */
    fun isDisplayable(timestamp: ApiTimestamp?): Boolean {
        val seconds = timestamp?._seconds ?: return false
        return seconds.isFinite() && seconds in MIN_EPOCH_SECOND..MAX_EPOCH_SECOND
    }

    /**
     * Format a Firestore timestamp as the publisher's calendar date. Unknown
     * or malformed timestamps return `null` — the details UI omits the row
     * rather than implying a value.
     */
    fun format(timestamp: ApiTimestamp?): String? {
        if (!isDisplayable(timestamp)) return null
        // Same null-safe read isDisplayable just made: the compiler cannot
        // carry non-nullability across the call, and a local keeps this line
        // from silently regressing into a `!!` if the guard ever moves.
        val seconds = timestamp?._seconds ?: return null
        val instant = Instant.ofEpochSecond(seconds.toLong())
        val publisherDate: ZonedDateTime = instant.atZone(PUBLISHER_TIME_ZONE)
        return FORMATTER.format(publisherDate)
    }
}
