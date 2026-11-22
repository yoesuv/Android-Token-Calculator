package com.yoesuv.tokencalculator.ui

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.AppWindowInfoProvider
import com.yoesuv.tokencalculator.navigation.AppNavHost
import com.yoesuv.tokencalculator.navigation.InitialTarget
import com.yoesuv.tokencalculator.ui.theme.ThemePreferenceStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

private const val TAG = "App"

@Composable
fun App(
    initialTarget: InitialTarget,
    darkTheme: Boolean,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // The Vite <ModelSelectionProvider> seam: ONE shared store above the nav
    // host so the catalog loads once and both screens read the same
    // selection. viewModel() keeps it across config changes, like any
    // activity-scoped ViewModel.
    val selectionStore: ModelSelectionStore = viewModel()

    // Theme is provided by the caller (MainActivity) so splash and app share
    // one TokenCalculatorTheme; this composable only persists user toggles.
    AppWindowInfoProvider { windowInfo ->
        AppNavHost(
                initialTarget = initialTarget,
                windowInfo = windowInfo,
                selectionStore = selectionStore,
                darkTheme = darkTheme,
                onToggleTheme = {
                    // Persist only on explicit user toggle (never write OS-derived mode).
                    // Read the latest saved value in the coroutine: `darkTheme` here
                    // can be stale when taps outpace recomposition, which would
                    // otherwise write the same value twice and lose a toggle.
                    scope.launch {
                        val current = ThemePreferenceStore.darkTheme(context).first() ?: darkTheme
                        // DataStore disk I/O can fail; never let a preference write
                        // take down the app. Other failures surface as before.
                        try {
                            ThemePreferenceStore.setDarkTheme(context, !current)
                        } catch (e: IOException) {
                            Log.w(TAG, "Failed to persist theme preference", e)
                        } catch (e: CancellationException) {
                            throw e
                        }
                    }
                },
            )
        }
}
