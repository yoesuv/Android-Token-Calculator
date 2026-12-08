package com.yoesuv.tokencalculator.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Part 04 — Firebase + App Check setup, port of the Vite `src/lib/firebase.ts`.
 *
 * On Android the platform-native provider (Play Integrity) plays the role the
 * web app fills with `ReCaptchaEnterpriseProvider`, per the build's
 * `firebase-appcheck-playintegrity` dependency. In debug, the Vite
 * `self.FIREBASE_APPCHECK_DEBUG_TOKEN` trick becomes the debug provider
 * factory: the SDK reads a pinned token from `FIREBASE_APPCHECK_DEBUG_TOKEN`
 * (in app/.env → BuildConfig) when set, else mints + prints a random one to
 * logcat on first launch and persists it — register it in Firebase Console →
 * App Check or the exchange fails.
 *
 * Firebase itself does not reject an empty config at initialization — it fails
 * later, asynchronously, as cryptic App Check errors while the catalog
 * silently never loads. Validate up front so the failure is one clear, named
 * message instead of guesswork.
 */
object FirebaseConfig {

    private const val TAG = "FirebaseConfig"

    /** App Check instance; `null` when required configuration is absent. */
    @Volatile
    var appCheck: FirebaseAppCheck? = null
        private set

    /**
     * Analytics instance; `null` when required configuration is absent, so
     * callers can skip logging instead of touching a half-initialized SDK.
     */
    @Volatile
    var analytics: FirebaseAnalytics? = null
        private set

    /**
     * The values the app cannot function without (Vite `REQUIRED_ENV`):
     * API key, project id, and app id. The App Check debug token and the
     * endpoint are validated by their own steps in [CatalogRepository.fetch].
     */
    fun configErrorMessage(): String {
        val missing = buildList {
            if (BuildConfigRefs.apiKey.isBlank()) add("FIREBASE_API_KEY")
            if (BuildConfigRefs.projectId.isBlank()) add("FIREBASE_PROJECT_ID")
            if (BuildConfigRefs.appId.isBlank()) add("FIREBASE_APP_ID")
        }
        if (missing.isEmpty()) return ""
        return "Missing required Firebase configuration: ${missing.joinToString(", ")}. " +
            "Add these to app/.env and rebuild the app."
    }

    fun isFirebaseConfigured(): Boolean = configErrorMessage().isEmpty()

    /**
     * Initialize Firebase + App Check exactly once, at app start (Vite runs
     * this at module import; on Android the Application class is the seam).
     *
     * When required configuration is absent, [appCheck] stays `null` so the
     * catalog fetch fails with the named missing-config message instead of
     * calling into a half-initialized App Check that never issues a token.
     */
    fun initialize(context: Context) {
        // Idempotent: installing a second provider factory replaces the first
        // (and re-creates its provider) for no gain. The Application is the
        // only caller today, but a re-entry — a test harness, a second
        // process entry point — must not redo the setup.
        if (appCheck != null) return
        val configMessage = configErrorMessage()
        if (configMessage.isNotEmpty()) {
            // Loud where it helps: the log names the exact unset variables for
            // whoever is standing up the app; the user gets the friendly card.
            Log.e(TAG, configMessage)
            return
        }
        val app = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        } else {
            FirebaseApp.getInstance()
        } ?: return

        // Bind App Check to the app instance resolved above: `getInstance()`
        // without an argument also uses the default app, but passing it makes
        // the intent explicit and guarantees the provider factory is installed
        // on exactly the app that was just initialized/resolved.
        val appCheck = FirebaseAppCheck.getInstance(app)
        appCheck.setTokenAutoRefreshEnabled(true)
        // Debug builds mirror the web dev path: a pinned build-time token (from
        // app/.env) is used as-is; unset falls back to the SDK's debug-token
        // flow, which mints + prints a token to logcat on first launch and
        // persists it — register it in Firebase Console → App Check or the
        // exchange fails. NEVER enable this in release — Play Integrity is the
        // release provider, matching the web build's dead-code elimination.
        val isDebug = BuildConfigRefs.isDebug
        if (isDebug) {
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance(),
            )
        } else {
            appCheck.installAppCheckProviderFactory(
                PlayIntegrityAppCheckProviderFactory.getInstance(),
            )
        }
        this.appCheck = appCheck

        // Analytics rides on the default app resolved above. The SDK's own
        // FirebaseInitProvider normally starts it from google-services.json,
        // but collection is bound explicitly here so the "configured or not"
        // decision stays in one place (an unconfigured build never enables
        // it, because this method returns before reaching this line).
        analytics = runCatching {
            FirebaseAnalytics.getInstance(context).apply { setAnalyticsCollectionEnabled(true) }
        }.onFailure {
            Log.w(TAG, "Analytics is unavailable; continuing without it", it)
        }.getOrNull()
    }
}

/**
 * BuildConfig indirection so unit tests (which have no real BuildConfig in
 * this module setup) never touch the fields directly in this object's init.
 */
private object BuildConfigRefs {
    val apiKey: String = com.yoesuv.tokencalculator.BuildConfig.FIREBASE_API_KEY
    val projectId: String = com.yoesuv.tokencalculator.BuildConfig.FIREBASE_PROJECT_ID
    val appId: String = com.yoesuv.tokencalculator.BuildConfig.FIREBASE_APP_ID
    val isDebug: Boolean = com.yoesuv.tokencalculator.BuildConfig.DEBUG
}
