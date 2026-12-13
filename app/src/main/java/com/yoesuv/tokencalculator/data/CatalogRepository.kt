package com.yoesuv.tokencalculator.data

import android.util.Log
import com.google.android.gms.tasks.OnCompleteListener
import com.google.android.gms.tasks.Task
import com.google.firebase.appcheck.FirebaseAppCheck
import com.yoesuv.tokencalculator.BuildConfig
import com.yoesuv.tokencalculator.domain.Catalog
import com.yoesuv.tokencalculator.domain.CatalogContract
import com.yoesuv.tokencalculator.domain.buildCatalog
import java.net.SocketTimeoutException
import java.net.URI
import javax.net.ssl.SSLException
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.accept
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType

/**
 * Part 04 — client for the model-catalog endpoint. The endpoint enforces
 * Firebase App Check, so every request carries the `X-Firebase-AppCheck`
 * header. Transport only: the row shape and its validation rules live in
 * `domain/CatalogModel.kt` (the catalog contract). Kotlin port of the Vite
 * `src/lib/models.ts`.
 */
class CatalogRepository {

    /**
     * Fetch the model catalog and the FX rate it publishes with it. The App
     * Check token is part of this response, not a second call: `currency`
     * rides on individual model rows, so one round trip yields both the
     * prices and the figure that converts them.
     *
     * Both legs are bounded at [CatalogContract.REQUEST_TIMEOUT_MS]: the
     * token exchange races the shared ceiling (below), and the `GET` itself
     * carries finite connect/read timeouts against the same deadline — so a
     * hung request settles as a failure instead of pinning the caller in
     * `loading`. Where that failure *surfaces* depends on the caller's state:
     * on a cold start it is the retry card, but once the bundled snapshot has
     * published, the fetch stays silent and the reason only reaches logcat and
     * Crashlytics (see `ModelSelectionStore.runFetch`).
     *
     * @throws CatalogRequestException (message is already human-readable) on
     * any failure the retry card can show.
     */
    suspend fun fetchCatalog(): Catalog {
        // App Check is `null` only when required config is unset (see
        // FirebaseConfig). Fail with the named-missing-config message rather
        // than a "use-before-activation" error that would describe a bug the
        // operator never caused.
        val appCheck = FirebaseConfig.appCheck
            ?: throw CatalogRequestException(FirebaseConfig.configErrorMessage())
        // Validate the endpoint *before* minting a token: a relative or
        // plain-http value would otherwise send the App Check token to the
        // wrong route or unencrypted, rather than failing with a clear
        // message.
        val endpoint = resolveModelsEndpoint()
        // getToken caches the App Check token and refreshes it automatically
        // (`isTokenAutoRefreshEnabled` on the App Check instance) — Vite
        // `getToken(appCheck)`, i.e. the non-limited-use flow.
        val token = getToken(appCheck)
        val body = httpGet(endpoint, token)
        // `unknown`, not a typed list: nothing about the response is trusted
        // until validateCatalogRows (inside buildCatalog) has checked ids,
        // names, and the price columns. The JSON→rows step lives in
        // CatalogJson.kt because the bundled snapshot (BundledCatalogSource)
        // must be parsed and validated exactly the same way.
        val rows = parseCatalogRows(body)
        return buildCatalog(rows)
    }

    /**
     * App Check token with the shared ceiling (Vite `withTimeout(getToken, …)`).
     * The SDK's token exchange has no built-in timeout: if the provider
     * stalls (Play Integrity verdict pending forever, DNS filtering,
     * offline), it never settles and the HTTP leg cannot rescue the caller.
     * Race it against [CatalogContract.REQUEST_TIMEOUT_MS] — the losing
     * race is left running on purpose: the SDK dedupes in-flight exchanges,
     * so a later retry awaits the same request rather than stacking another
     * one.
     *
     * Every failure — stalled or rejected — is reported to Crashlytics (see
     * [CatalogRequestException.reportable]); only cancellation passes through
     * silently, because the caller asked for it.
     */
    private suspend fun getToken(appCheck: FirebaseAppCheck): String =
        try {
            withTimeout(CatalogContract.REQUEST_TIMEOUT_MS) {
                appCheck.getAppCheckToken(false).await()
            }.token
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "App Check token exchange timed out", e)
            throw CatalogRequestException(
                message = "App verification timed out. Please try again.",
                cause = e,
                // Reported: an exchange that outlives the ceiling is *stuck*,
                // not merely slow — Play Integrity verdict pending, DNS
                // filtered, or a connection that never establishes. The retry
                // card shows the same sentence for all of them, so the
                // dashboard is the only place the real cause surfaces. Tagged
                // apart from `app_check_token` so a stall is distinguishable
                // from a refusal without reading the stack.
                reportable = true,
                diagnostics = mapOf("failure" to "app_check_token_timeout"),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "App Check token exchange failed", e)
            throw CatalogRequestException(
                message = "App verification failed. Please try again.",
                cause = e,
                // Reported: an exchange that fails on a device with network is
                // an App Check / Play Integrity problem on our side (mis-keyed
                // project, revoked debug token), not something the retry card
                // can fix. Offline devices are the price of that signal —
                // without the cause there is no way to tell the two apart
                // after the fact, and this is the failure that makes the
                // catalog never load at all.
                reportable = true,
                diagnostics = mapOf("failure" to "app_check_token"),
            )
        }

    /**
     * GET via the Ktor Android engine, carrying the App Check token (Vite's
     * axios call: `redirect: 'error'` → redirects are refused, `timeout:
     * 30_000` bounds the whole request so a stalled one settles as a failure
     * instead of leaving the caller waiting indefinitely).
     *
     * The Vite `timeout: 30_000` bounds connect, headers, and body together —
     * not each phase — so [HttpTimeout] is configured with one shared ceiling
     * ([CatalogContract.REQUEST_TIMEOUT_MS]) on all three Ktor timeout knobs.
     * The request is a suspend call, so outer cancellation (screen left,
     * retry superseded) aborts the transfer instead of reading to the end.
     */
    private suspend fun httpGet(endpoint: String, token: String): String =
        try {
            val response = httpClient.get(endpoint) {
                header("X-Firebase-AppCheck", token)
                accept(ContentType.Application.Json)
            }
            if (response.status.value !in 200..299) {
                // Read the body (bounded — the request timeout is still armed)
                // so the API's own rejection reason (App Check, quota) reaches
                // logcat instead of dying as a bare status code, and so the
                // connection's body is consumed rather than abandoned. A read
                // failure must not mask the status: it only drops the detail.
                val detail = runCatching { response.bodyAsText().take(ERROR_BODY_LIMIT) }
                    .getOrNull()
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                Log.w(
                    TAG,
                    "Models API rejected the request (HTTP ${response.status.value}): " +
                        (detail ?: "<no response body>"),
                )
                // 3xx included: redirects are refused, not followed
                // (Vite `redirect: 'error'`, Ktor `followRedirects = false`).
                throw CatalogRequestException(
                    message = "The models API rejected the request " +
                        "(HTTP ${response.status.value}).",
                    // Reported: the endpoint answered, so this is a deploy,
                    // App Check, or quota fault — always a bug, never the
                    // user's connection. The status is the first thing anyone
                    // triaging it will ask for.
                    reportable = true,
                    diagnostics = mapOf("http_status" to response.status.value.toString()),
                )
            }
            response.bodyAsText()
        } catch (e: CatalogRequestException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Ktor surfaces connect/request/socket timeouts and unreachable
            // hosts (DNS, no network) as exceptions; the retry card shows one
            // human-readable message for all of them — and this is the one
            // place that can still tell them apart, so the class name rides
            // along in the report.
            //
            // Reported when the failure cannot be blamed on the user's
            // connectivity. A host that answers but fails the TLS handshake
            // (bad chain, expired cert, wrong SNI) and a connection that
            // stalls past the ceiling are both ours; a device that is simply
            // offline or cannot resolve the name is what the retry card
            // exists for. Ktor's own timeout types are checked first because
            // `ConnectTimeoutException` extends `java.net.ConnectException`
            // (`HttpRequestTimeoutException` extends `IOException`), so a
            // stalled request would otherwise be filed with the offline
            // bucket it is not part of.
            throw CatalogRequestException(
                message = "Could not reach the models API. Check your connection and try again.",
                // The original is chained: the message is written for the
                // retry card, and without the cause a report has no stack —
                // every transport failure would collapse into one
                // indistinguishable entry.
                cause = e,
                reportable = isTransportDefect(e),
                diagnostics = mapOf("transport" to e.javaClass.simpleName),
            )
        }

    /**
     * Resolve the catalog endpoint from raw config, failing closed on the
     * ways a mis-set `AI_MODELS_URL` misbehaves instead of erroring cleanly:
     *  - an empty or relative value makes the client hit the *current
     *    origin*, sending the App Check token to the wrong route; anything
     *    not an absolute URL is rejected.
     *  - a plain-`http` URL sends that token unencrypted. Production must be
     *    `https`; the debug build may use `http` only for the emulator's
     *    loopback host, where transport encryption is moot.
     */
    private fun resolveModelsEndpoint(): String {
        val raw = CatalogContract.AI_MODELS_URL.trim()
        if (raw.isEmpty()) {
            throw CatalogRequestException(
                "Missing required configuration: AI_MODELS_URL. Add it to app/.env and rebuild the app.",
            )
        }
        val endpoint: URI = try {
            URI(raw)
        } catch (e: Exception) {
            throw CatalogRequestException(
                "AI_MODELS_URL must be an absolute URL, got \"$raw\" — " +
                    "a relative URL sends the App Check token to the current host.",
            )
        }
        val scheme = endpoint.scheme?.lowercase() ?: ""
        val host = endpoint.host?.lowercase() ?: ""
        val loopbackHttp = scheme == "http" && host in LOOPBACK_HOSTS
        if (scheme == "https" || (loopbackHttp && BuildConfig.DEBUG)) {
            return endpoint.toASCIIString()
        }
        throw CatalogRequestException(
            if (loopbackHttp) {
                "AI_MODELS_URL may use http only for the local emulator in debug builds; " +
                    "production requires https."
            } else {
                "AI_MODELS_URL must be an https URL so the App Check token is never " +
                    "sent unencrypted."
            },
        )
    }

    private companion object {
        const val TAG = "CatalogRepository"

        /**
         * Whether a failed `GET` points at the client/endpoint rather than at
         * the device's connectivity — the line [httpGet] draws for failures
         * the endpoint itself never answered (a status code already decides
         * for itself, over there).
         */
        fun isTransportDefect(e: Throwable): Boolean = when (e) {
            // Ktor's own ceilings: a request that outlived the timeout armed
            // on the engine. Kept first so neither falls through to the
            // `ConnectException` branch below.
            is HttpRequestTimeoutException, is ConnectTimeoutException -> true
            // Handshake / trust failures: the host is reachable, so "check
            // your connection" cannot be the explanation.
            is SSLException -> true
            // Timeout surfaced unwrapped (a socket read that never returned).
            is SocketTimeoutException -> true
            // Offline, DNS failure, connection refused, no route to the host
            // (ICMP host/net unreachable — a VPN or firewall rejecting the
            // route, so a connectivity failure like DNS/refused above, not a
            // client defect: reporting it would flood the dashboard with
            // every device on a restrictive network), and everything else
            // not named above: the retry card's job, not the dashboard's.
            else -> false
        }

        /** How much of a rejected response body is logged (an error page can be huge). */
        const val ERROR_BODY_LIMIT = 2_000

        /**
         * One shared client for the process: the Android engine owns a thread
         * pool, so it must not be rebuilt per request. Config mirrors the Vite
         * axios call — redirects refused (`redirect: 'error'`) and one 30 s
         * ceiling covering connect + request + body (`timeout: 30_000`).
         * Status codes are mapped to the retry-card messages in [httpGet]
         * (`expectSuccess = false`), not thrown as generic HTTP errors.
         */
        private val httpClient: HttpClient by lazy {
            HttpClient(Android) {
                followRedirects = false
                expectSuccess = false
                install(HttpTimeout) {
                    connectTimeoutMillis = CatalogContract.REQUEST_TIMEOUT_MS
                    requestTimeoutMillis = CatalogContract.REQUEST_TIMEOUT_MS
                    socketTimeoutMillis = CatalogContract.REQUEST_TIMEOUT_MS
                }
            }
        }

        /** Hosts the Firebase emulator can serve over plain `http` in debug. */
        val LOOPBACK_HOSTS = setOf("localhost", "127.0.0.1", "::1", "[::1]")
    }
}

/**
 * A failed catalog request (message is already human-readable).
 *
 * @param cause the original failure, when there is one. Chained because the
 *   message is written for the retry card — the stack trace behind it is what
 *   makes a non-fatal report actionable.
 * @param reportable whether the failure is worth a Crashlytics non-fatal. The
 *   throw site decides, because it is the only place that knows: a rejection,
 *   a failed App Check exchange, a token exchange that times out, and a
 *   transport failure that the device's connectivity cannot explain are ours
 *   to fix, while plain offline and misconfiguration are what the retry card
 *   exists for and would otherwise flood the dashboard. See `CrashReporter`.
 * @param diagnostics extra key/value pairs attached to the non-fatal report
 *   (e.g. the HTTP status); namespaced by `CrashReporter`.
 */
class CatalogRequestException(
    message: String,
    cause: Throwable? = null,
    val reportable: Boolean = false,
    val diagnostics: Map<String, String> = emptyMap(),
) : Exception(message, cause)

/** Await a Google Play Services `Task` from a coroutine (no extra dependency). */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { continuation ->
    // The listener is registered through a mutable cell so cancellation can
    // *detach* the continuation from it: `play-services-tasks` (18.4.0, via
    // firebase-bom 35.2.0) has no `removeOnCompleteListener`, so the Task keeps
    // the listener for its lifetime — but a cancelled coroutine no longer has
    // to be reachable from it. Capturing `continuation` directly (as the naive
    // version does) would pin the coroutine context for the life of the
    // process in the exact case the `withTimeout` guard exists for: a hung App
    // Check exchange that never settles.
    var pending: Continuation<T>? = continuation
    val listener = OnCompleteListener<T> { task ->
        val target = pending ?: return@OnCompleteListener
        pending = null
        if (task.isSuccessful) {
            target.resume(task.result)
        } else {
            target.resumeWithException(
                task.exception ?: IllegalStateException("App verification failed."),
            )
        }
    }
    continuation.invokeOnCancellation { pending = null }
    addOnCompleteListener(listener)
    // The token exchange itself is not cancellable mid-flight; on outer
    // cancellation (e.g. the withTimeout race lost) it is left running —
    // intentional, the SDK dedupes in-flight exchanges, so a retry awaits the
    // same request.
}
