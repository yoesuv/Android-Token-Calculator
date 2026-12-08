package com.yoesuv.tokencalculator.data

import com.yoesuv.tokencalculator.domain.CatalogParseException
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.TimeoutException
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The noise filter behind the catalog's non-fatal reports.
 *
 * The value of a crash dashboard is set by what it *doesn't* show: reporting
 * every failed fetch would bury a real defect under the user's connectivity, so
 * these tests pin the line between "ours to fix" and "the retry card's job".
 * `recordIfActionable` itself is not exercised here — it needs an initialized
 * Firebase app — but it is a guard over [CrashReporter.isActionable], which is
 * where the judgement lives.
 */
class CrashReporterTest {

    @Test
    fun `a rejected request is reported`() {
        assertTrue(
            CrashReporter.isActionable(
                CatalogRequestException(
                    message = "The models API rejected the request (HTTP 403).",
                    reportable = true,
                    diagnostics = mapOf("http_status" to "403"),
                ),
            ),
        )
    }

    @Test
    fun `a failed App Check exchange is reported`() {
        assertTrue(
            CrashReporter.isActionable(
                CatalogRequestException(
                    message = "App verification failed. Please try again.",
                    cause = IllegalStateException("Play Integrity verdict rejected"),
                    reportable = true,
                    diagnostics = mapOf("failure" to "app_check_token"),
                ),
            ),
        )
    }

    @Test
    fun `an App Check exchange that times out is reported`() {
        // A stalled exchange shows the same retry-card sentence as a rejected
        // one, so the dashboard is the only place the difference survives.
        assertTrue(
            CrashReporter.isActionable(
                CatalogRequestException(
                    message = "App verification timed out. Please try again.",
                    cause = TimeoutException("App Check exchange never settled"),
                    reportable = true,
                    diagnostics = mapOf("failure" to "app_check_token_timeout"),
                ),
            ),
        )
    }

    @Test
    fun `an offline catalog fetch is not reported`() {
        // The throw site classified it as the user's network, so neither the
        // retry-card message nor the wrapped IOException may sneak it back in.
        assertFalse(
            CrashReporter.isActionable(
                CatalogRequestException("Could not reach the models API.", UnknownHostException("no dns")),
            ),
        )
    }

    @Test
    fun `a misconfigured endpoint is not reported`() {
        assertFalse(
            CrashReporter.isActionable(
                CatalogRequestException("Missing required configuration: AI_MODELS_URL."),
            ),
        )
    }

    @Test
    fun `a rejected payload is always reported`() {
        // Schema drift: the shipped client and the endpoint disagree. Nothing
        // the user can do, nothing the retry card can explain away.
        assertTrue(CrashReporter.isActionable(CatalogParseException("unexpected response shape")))
        assertTrue(
            CrashReporter.isActionable(
                CatalogParseException("unexpected response shape", IOException("body truncated")),
            ),
        )
    }

    @Test
    fun `an unreadable bundled asset is left to logcat`() {
        // A missing snapshot asset is covered by the live fetch anyway; only a
        // parse rejection there is worth a report (see the test above).
        assertFalse(CrashReporter.isActionable(IOException("asset not found")))
    }
}
