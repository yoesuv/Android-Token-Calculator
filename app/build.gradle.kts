import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
    base
}

val appApplicationId = "com.yoesuv.tokencalculator"
val appVersionName = "1.0.0"

// Build-time config loaded from app/.env; every KEY=VALUE becomes a BuildConfig String field.
val envProps = Properties().apply {
    val envFile = file(".env")
    if (envFile.exists()) envFile.inputStream().use { load(it) }
}

// Signing keys: read from app/.env but never exposed as BuildConfig fields.
val signingEnvKeys = setOf("KEYSTORE_FILE", "KEYSTORE_ALIAS", "KEYSTORE_PASSWORD", "KEY_PASSWORD")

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
            storeFile = rootProject.file(envProps.getProperty("KEYSTORE_FILE"))
            storePassword = envProps.getProperty("KEYSTORE_PASSWORD")
            keyAlias = envProps.getProperty("KEYSTORE_ALIAS")
            keyPassword = envProps.getProperty("KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = appApplicationId
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = appVersionName

        envProps.forEach { (key, value) ->
            if (key.toString() !in signingEnvKeys) {
                buildConfigField("String", key.toString(), "\"$value\"")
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
    implementation(libs.firebase.appcheck.debug)
    implementation(libs.firebase.appcheck.playintegrity)
    // Part 04 — Ktor client for the catalog GET (replaces the raw
    // HttpURLConnection leg); versions pinned in libs.versions.toml.
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.android)
    testImplementation(libs.kotlinx.coroutines.test)
}
