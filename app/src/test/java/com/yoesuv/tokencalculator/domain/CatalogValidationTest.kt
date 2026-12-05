package com.yoesuv.tokencalculator.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The catalog contract's edges: what a row may publish, and what the date
 * formatter is allowed to do with it. Both regressions covered here were
 * reachable from the API alone — no caller needed to misbehave.
 */
class CatalogValidationTest {

    /** Sentinel: the row simply does not carry a `description` key. */
    private object Absent

    private fun row(
        id: String = "m1",
        name: String = "openai/gpt-4o",
        input: Any? = 200.0,
        output: Any? = 800.0,
        context: Any? = 128_000.0,
        max: Any? = null,
        currency: Any? = null,
        description: Any? = Absent,
    ): Map<String, Any?> = buildMap {
        put("id", id)
        put("name", name)
        put("input", input)
        put("output", output)
        put("context", context)
        if (max != null) put("max", max)
        if (currency != null) put("currency", currency)
        if (description !== Absent) put("description", description)
        put("modalities", listOf("text"))
    }

    // -----------------------------------------------------------------
    // Date range: a "displayable" timestamp must never throw in format()
    // -----------------------------------------------------------------

    @Test
    fun `timestamp just outside the Instant range is not displayable`() {
        // Double.toLong() saturates to Long.MAX_VALUE here, and
        // Instant.ofEpochSecond then throws rather than clamping.
        val tooBig = ApiTimestamp(_seconds = 1e17, _nanoseconds = 0.0)
        assertFalse(CatalogDateFormat.isDisplayable(tooBig))
        assertNull(CatalogDateFormat.format(tooBig))
    }

    @Test
    fun `negative out of range timestamp is not displayable`() {
        val tooSmall = ApiTimestamp(_seconds = -1e30, _nanoseconds = 0.0)
        assertFalse(CatalogDateFormat.isDisplayable(tooSmall))
        assertNull(CatalogDateFormat.format(tooSmall))
    }

    @Test
    fun `ordinary catalog timestamp still formats`() {
        // 2025-10-09T08:53:20Z, formatted in the publisher calendar.
        val ts = ApiTimestamp(_seconds = 1_760_000_000.0, _nanoseconds = 0.0)
        assertTrue(CatalogDateFormat.isDisplayable(ts))
        assertEquals("9 October 2025", CatalogDateFormat.format(ts))
    }

    @Test
    fun `null and non-finite timestamps are not displayable`() {
        assertFalse(CatalogDateFormat.isDisplayable(null))
        assertFalse(CatalogDateFormat.isDisplayable(ApiTimestamp(Double.NaN, 0.0)))
        assertFalse(CatalogDateFormat.isDisplayable(ApiTimestamp(Double.POSITIVE_INFINITY, 0.0)))
    }

    // -----------------------------------------------------------------
    // Row validation: context and max must be positive, prices may be zero
    // -----------------------------------------------------------------

    @Test
    fun `zero context is rejected`() {
        assertThrows(CatalogParseException::class.java) {
            validateCatalogRows(listOf(row(context = 0.0)))
        }
    }

    @Test
    fun `negative context is rejected`() {
        assertThrows(CatalogParseException::class.java) {
            validateCatalogRows(listOf(row(context = -1.0)))
        }
    }

    @Test
    fun `zero max is rejected but absent max is accepted`() {
        assertThrows(CatalogParseException::class.java) {
            validateCatalogRows(listOf(row(max = 0.0)))
        }
        assertEquals(1, validateCatalogRows(listOf(row(max = null))).size)
    }

    @Test
    fun `zero price is still a legitimate free rate`() {
        val models = validateCatalogRows(listOf(row(input = 0.0, output = 0.0)))
        assertEquals(0.0, models.single().input, 0.0)
        assertEquals(0.0, models.single().output, 0.0)
    }

    // -----------------------------------------------------------------
    // currency: unvalidated, so non-map entries are dropped, not cast
    // -----------------------------------------------------------------

    @Test
    fun `currency list drops non-map entries instead of throwing`() {
        val models = validateCatalogRows(
            listOf(row(currency = listOf(mapOf("IDR" to 15_000.0), "not-a-map", 42))),
        )
        assertEquals(listOf(mapOf<String, Any?>("IDR" to 15_000.0)), models.single().currency)
    }

    @Test
    fun `empty currency list becomes null`() {
        val models = validateCatalogRows(listOf(row(currency = listOf("junk"))))
        assertNull(models.single().currency)
    }

    @Test
    fun `rates are still collected from the raw row when currency has junk`() {
        // The FX scan reads raw maps, so it must survive the same junk that
        // the typed field just filtered out.
        val catalog = buildCatalog(listOf(row(currency = listOf(mapOf("IDR" to 15_000.0), "junk"))))
        assertEquals(15_000.0, catalog.rates.getValue("IDR"), 0.0)
    }

    // -----------------------------------------------------------------
    // description: optional and unvalidated, so it degrades instead of
    // rejecting a row whose prices and identity are fine
    // -----------------------------------------------------------------

    @Test
    fun `row without a description yields null`() {
        val models = validateCatalogRows(listOf(row()))
        assertNull(models.single().description)
    }

    @Test
    fun `non-string description degrades to null instead of rejecting the row`() {
        val models = validateCatalogRows(listOf(row(description = 42)))
        assertNull(models.single().description)
        // The rest of the row is untouched by the bad blurb.
        assertEquals(200.0, models.single().input, 0.0)
    }

    @Test
    fun `blank description becomes null`() {
        val models = validateCatalogRows(listOf(row(description = "   \n\t ")))
        assertNull(models.single().description)
    }

    @Test
    fun `description is trimmed and its hard wraps collapsed`() {
        // The catalog hard-wraps prose at a column; the mapper is the one place
        // that turns it back into single-spaced sentences.
        val models = validateCatalogRows(
            listOf(row(description = "  First line\n continues\there  \n\n and ends.  ")),
        )
        assertEquals("First line continues here and ends.", models.single().description)
    }

    @Test
    fun `normalized description reaches the display model`() {
        val catalog = buildCatalog(
            listOf(row(id = "8hY949IyO0mCbWc3Jagu", description = "Amazon Ergo is\n a model. ")),
        )
        val model = catalog.models.single()
        assertEquals("8hY949IyO0mCbWc3Jagu", model.id)
        assertEquals("Amazon Ergo is a model.", model.description)
    }
}
