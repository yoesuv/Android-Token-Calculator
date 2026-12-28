import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
    base
}

val appApplicationId = "com.yoesuv.tokencalculator"
val appVersionName = "1.0.3"
val appVersionCode = 4

// Build-time config loaded from app/.env; every KEY=VALUE becomes a BuildConfig String field.
val envProps = Properties().apply {
    val envFile = file(".env")
    if (envFile.exists()) envFile.inputStream().use { load(it) }
}

// Signing keys: read from app/.env but never exposed as BuildConfig fields.
val signingEnvKeys = setOf("KEYSTORE_FILE", "KEYSTORE_ALIAS", "KEYSTORE_PASSWORD", "KEY_PASSWORD")

/** Java string literal for a BuildConfig field; never let .env text inject source. */
fun javaStringLiteral(value: String): String {
    val escaped = buildString {
        value.forEach { ch ->
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }
    return "\"$escaped\""
}

base {
    archivesName = "$appApplicationId-v$appVersionName"
}

android {
    namespace = appApplicationId
    compileSdk {
        version = release(37)
    }

    signingConfigs {
        create("yusuf") {
            val keystorePath = envProps.getProperty("KEYSTORE_FILE")?.trim()
            storeFile = if (keystorePath.isNullOrEmpty()) {
                // No .env yet: point at a non-existent file with a clear name.
                rootProject.file("app/missing-keystore.keystore")
            } else {
                rootProject.file(keystorePath)
            }
            storePassword = envProps.getProperty("KEYSTORE_PASSWORD")
            keyAlias = envProps.getProperty("KEYSTORE_ALIAS")
            keyPassword = envProps.getProperty("KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = appApplicationId
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        envProps.forEach { (key, value) ->
            if (key.toString() !in signingEnvKeys) {
                buildConfigField("String", key.toString(), javaStringLiteral(value.toString()))
            }
        }

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("yusuf")
        }
        release {
            signingConfig = signingConfigs.getByName("yusuf")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        // Part 04: CatalogDateFormat uses java.time (Instant/ZoneId/…), which on minSdk 24
        // requires core library desugaring.
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.material.icons.extended)
    implementation(libs.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.window)
    // Part 04 — Firebase App Check (Play Integrity) for the protected catalog
    // request; versions come from the BOM platform.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.appcheck)
    // Debug provider ships only in debug builds: in release the provider
    // factory is Play Integrity, so the debug artifact would be dead weight
    // (and a token-minting path that must never exist in production).
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.firebase.appcheck.playintegrity)
    // Analytics (version comes from the Firebase BOM platform above). The SDK
    // self-initializes from google-services.json via FirebaseInitProvider;
    // FirebaseConfig re-binds collection to the default app at start-up.
    implementation(libs.firebase.analytics)
    // Crash reporting (version comes from the Firebase BOM platform above).
    implementation(libs.firebase.crashlytics)
    // Part 04 — Ktor client for the catalog GET (replaces the raw
    // HttpURLConnection leg); versions pinned in libs.versions.toml.
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.android)
    // In-app updates (flexible, startup check, release builds only — gated in
    // InAppUpdateViewModel by !BuildConfig.DEBUG).
    implementation(libs.play.app.update.ktx)
    testImplementation(libs.kotlinx.coroutines.test)
}
