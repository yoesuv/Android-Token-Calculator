package com.yoesuv.tokencalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.yoesuv.tokencalculator.navigation.InitialTargetResolver
import com.yoesuv.tokencalculator.ui.App
import com.yoesuv.tokencalculator.ui.theme.ThemePreferenceStore
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import kotlinx.coroutines.delay

private const val SPLASH_TIMEOUT_MILLIS = 3_000L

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
            val savedTheme by ThemePreferenceStore.darkTheme(applicationContext)
                .collectAsState(initial = null)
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

@Composable
private fun SplashScreen(modifier: Modifier = Modifier) {
    Column(
        // Paint the scheme background explicitly: the window background from
        // the XML theme follows the SYSTEM mode, so without this the splash
        // canvas would mismatch the app theme when the saved preference
        // differs from the OS setting.
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            fontSize = 28.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
