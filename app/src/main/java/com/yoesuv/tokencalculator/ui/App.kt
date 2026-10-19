package com.yoesuv.tokencalculator.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.AppWindowInfoProvider
import com.yoesuv.tokencalculator.navigation.AppNavHost
import com.yoesuv.tokencalculator.navigation.InitialTarget
import com.yoesuv.tokencalculator.ui.theme.ThemePreferenceStore
import kotlinx.coroutines.launch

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
                    scope.launch { ThemePreferenceStore.setDarkTheme(context, !darkTheme) }
                },
            )
        }
}
