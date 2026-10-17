package com.yoesuv.tokencalculator

import android.app.Application
import com.yoesuv.tokencalculator.data.FirebaseConfig

/**
 * Part 04 — Application seam for Firebase/App Check setup. The Vite app
 * initializes Firebase at module import; on Android that moment is the
 * [Application] constructor, before any UI (or deep link) can touch the
 * catalog.
 */
class TokenCalculatorApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseConfig.initialize(this)
    }
}
