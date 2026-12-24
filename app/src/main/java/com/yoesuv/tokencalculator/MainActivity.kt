package com.yoesuv.tokencalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.yoesuv.tokencalculator.navigation.InitialTargetResolver
import com.yoesuv.tokencalculator.ui.App
import com.yoesuv.tokencalculator.ui.screens.splash.SPLASH_TIMEOUT_MILLIS
import androidx.compose.ui.Modifier
import com.yoesuv.tokencalculator.ui.screens.splash.SplashScreen
import com.yoesuv.tokencalculator.ui.theme.Motion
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

                // Stacked in one Box rather than an if/else so the launch lands
                // as a handoff: the whole calculator used to teleport in over
                // the wordmark on a single frame. Exit-lead — see the Motion
                // handoff tokens for why the two fades must not start together.
                // AnimatedVisibility drops its content once the exit settles, so
                // App still composes for the first time on exactly the frame the
                // timer fires, keeping the ON_RESUME replay contract in App.kt
                // (and the skip-first-resume logic) untouched.
                //
                // The Box paints the scheme background itself for the same
                // reason SplashScreen does: the window background from the XML
                // theme follows the SYSTEM mode, so while App fades in at
                // partial alpha the light `tc_background` would show through on
                // a device whose system mode disagrees with the saved
                // preference — a captured frame of this measured a 2.4x luma
                // spike. Fading up from the theme canvas instead of the window
                // canvas removes it.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    AnimatedVisibility(
                        visible = !showSplash,
                        enter = fadeIn(
                            tween(
                                durationMillis = Motion.HandoffAppInDuration,
                                delayMillis = Motion.HandoffAppInDelay,
                                easing = Motion.EaseOut,
                            ),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        App(initialTarget = initialTarget, darkTheme = darkTheme)
                    }
                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(
                            tween(
                                durationMillis = Motion.HandoffSplashOutDuration,
                                easing = Motion.EaseOut,
                            ),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        SplashScreen()
                    }
                }
            }
        }
    }
}
