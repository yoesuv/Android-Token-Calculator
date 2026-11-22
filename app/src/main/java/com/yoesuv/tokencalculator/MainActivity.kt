package com.yoesuv.tokencalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yoesuv.tokencalculator.navigation.InitialTargetResolver
import com.yoesuv.tokencalculator.ui.App
import com.yoesuv.tokencalculator.ui.screens.splash.SPLASH_TIMEOUT_MILLIS
import com.yoesuv.tokencalculator.ui.screens.splash.SplashScreen
import com.yoesuv.tokencalculator.ui.theme.ThemePreferenceStore
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialTarget = InitialTargetResolver.resolve(intent?.dataString)
        setContent {
            // Resolve the theme ONCE here (saved preference ?: system) so the
            // splash and the app below it render the same scheme. Reading the
            // preference only inside App() made the splash follow the system
            // theme and visibly flip when App appeared.
            val systemDark = isSystemInDarkTheme()
            // Hoisted into `remember`: the store builds a new Flow on every
            // call, and `collectAsState` keys its subscription on that
            // instance — an inline Flow would re-collect and reset to the
            // `initial = null` fallback whenever this block re-executes.
            val themeFlow = remember { ThemePreferenceStore.darkTheme(applicationContext) }
            val savedTheme by themeFlow.collectAsState(initial = null)
            val darkTheme = savedTheme ?: systemDark

            TokenCalculatorTheme(darkTheme = darkTheme) {
                var showSplash by remember { mutableStateOf(true) }

                LaunchedEffect(Unit) {
                    delay(SPLASH_TIMEOUT_MILLIS)
                    showSplash = false
                }

                if (showSplash) {
                    SplashScreen()
                } else {
                    App(initialTarget = initialTarget, darkTheme = darkTheme)
                }
            }
        }
    }
}
