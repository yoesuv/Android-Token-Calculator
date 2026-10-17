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
     * True when [timestamp] is a *displayable* catalog timestamp (Vite
     * `isDisplayableTimestamp`): a real, finite `_seconds` field.
     */
    fun isDisplayable(timestamp: ApiTimestamp?): Boolean =
        timestamp != null && timestamp._seconds.isFinite()

    /**
     * Format a Firestore timestamp as the publisher's calendar date. Unknown
     * or malformed timestamps return `null` — the details UI omits the row
     * rather than implying a value.
     */
    fun format(timestamp: ApiTimestamp?): String? {
        if (!isDisplayable(timestamp)) return null
        val instant = Instant.ofEpochSecond(timestamp!!._seconds.toLong())
        val publisherDate: ZonedDateTime = instant.atZone(PUBLISHER_TIME_ZONE)
        return FORMATTER.format(publisherDate)
    }
}
