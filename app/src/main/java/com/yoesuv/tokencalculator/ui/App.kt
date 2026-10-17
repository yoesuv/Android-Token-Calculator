package com.yoesuv.tokencalculator.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.AppWindowInfoProvider
import com.yoesuv.tokencalculator.navigation.AppNavHost
import com.yoesuv.tokencalculator.navigation.InitialTarget
import com.yoesuv.tokencalculator.ui.theme.ThemePreferenceStore
import com.yoesuv.tokencalculator.ui.theme.TokenCalculatorTheme
import kotlinx.coroutines.launch

@Composable
fun App(initialTarget: InitialTarget) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val savedTheme by ThemePreferenceStore.darkTheme(context).collectAsState(initial = null)
    val darkTheme = savedTheme ?: systemDark
    val scope = rememberCoroutineScope()
    // The Vite <ModelSelectionProvider> seam: ONE shared store above the nav
    // host so the catalog loads once and both screens read the same
    // selection. viewModel() keeps it across config changes, like any
    // activity-scoped ViewModel.
    val selectionStore: ModelSelectionStore = viewModel()

    TokenCalculatorTheme(darkTheme = darkTheme) {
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
}
