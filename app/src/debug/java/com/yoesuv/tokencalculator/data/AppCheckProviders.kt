package com.yoesuv.tokencalculator.data

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug builds mirror the web dev path: a pinned build-time token (from
 * app/.env) is used as-is; unset falls back to the SDK's debug-token flow,
 * which mints + prints a token to logcat on first launch and persists it —
 * register it in Firebase Console → App Check or the exchange fails.
 *
 * Lives in the `debug` source set so the debug provider — and its
 * token-minting path — cannot exist in a release build at all: the release
 * variant compiles against the same function instead, which
 * is Play Integrity only.
 */
internal fun appCheckProviderFactory(): AppCheckProviderFactory =
    DebugAppCheckProviderFactory.getInstance()
