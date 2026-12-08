package com.yoesuv.tokencalculator.data

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Release App Check is the platform-native provider (Play Integrity), playing
 * the role the web app fills with `ReCaptchaEnterpriseProvider`. Lives in the
 * `release` source set so the debug provider — and its token-minting path —
 * is compile-time absent from release builds, not just dead code.
 */
internal fun appCheckProviderFactory(): AppCheckProviderFactory =
    PlayIntegrityAppCheckProviderFactory.getInstance()
