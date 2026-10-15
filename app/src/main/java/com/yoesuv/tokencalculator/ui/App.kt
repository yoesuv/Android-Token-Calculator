package com.yoesuv.tokencalculator.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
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

    TokenCalculatorTheme(darkTheme = darkTheme) {
        AppWindowInfoProvider { windowInfo ->
            AppNavHost(
                initialTarget = initialTarget,
                windowInfo = windowInfo,
                darkTheme = darkTheme,
                onToggleTheme = {
                    // Persist only on explicit user toggle (never write OS-derived mode).
                    scope.launch { ThemePreferenceStore.setDarkTheme(context, !darkTheme) }
                },
            )
        }
    }
}
