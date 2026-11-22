package com.yoesuv.tokencalculator.ui.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.yoesuv.tokencalculator.R

/** How long the splash stays up before the app takes over. */
const val SPLASH_TIMEOUT_MILLIS = 2_000L

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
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
            // Not a hand-picked size: headlineMedium is 28 sp in Type.kt, so the
            // splash keeps its look while following any typography change.
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}
