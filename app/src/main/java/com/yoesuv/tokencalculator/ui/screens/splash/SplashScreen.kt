package com.yoesuv.tokencalculator.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import com.yoesuv.tokencalculator.R
import com.yoesuv.tokencalculator.ui.theme.Motion

/**
 * How long the splash stays up before the app takes over.
 *
 * This is a plain [kotlinx.coroutines.delay], not an animation: the system
 * animator duration scale collapses the motion built on top of it (the
 * wordmark settle here, the handoff fade in MainActivity) but NOT this wait,
 * so a user with animations turned off still sits here for the full 2 s.
 */
const val SPLASH_TIMEOUT_MILLIS = 2_000L

@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    // One-shot settle so the wordmark arrives rather than materialising on the
    // first drawn frame — the XML window background is the same colour as this
    // canvas, so without it the text just pops into existence. The value is
    // `remember`ed, not derived from a state flip, so a recomposition can never
    // replay the entrance, and it is not a loop: nothing here advertises
    // progress, because nothing is loading (the catalog answers from
    // BundledCatalogSource).
    val wordmarkIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        wordmarkIn.animateTo(1f, Motion.out(Motion.SplashWordmarkInDuration))
    }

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
            // Layer effects on the wordmark alone — scaling the full-bleed
            // background would pull its edges off-canvas for no visible gain.
            // 0.97 → 1, never from 0: a zoom from nothing reads as a pop.
            modifier = Modifier.graphicsLayer {
                val progress = wordmarkIn.value
                alpha = progress
                val scale = 0.97f + 0.03f * progress
                scaleX = scale
                scaleY = scale
            },
        )
    }
}
