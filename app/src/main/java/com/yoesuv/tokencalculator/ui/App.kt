package com.yoesuv.tokencalculator.ui

import android.app.Activity
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.yoesuv.tokencalculator.adaptive.AppWindowInfo
import com.yoesuv.tokencalculator.adaptive.AppWindowInfoProvider
import com.yoesuv.tokencalculator.navigation.AppNavHost
import com.yoesuv.tokencalculator.navigation.InitialTarget
import com.yoesuv.tokencalculator.ui.components.InAppUpdateDialog
import com.yoesuv.tokencalculator.ui.theme.ThemePreferenceStore
import com.yoesuv.tokencalculator.update.InAppUpdateViewModel
import com.yoesuv.tokencalculator.update.PlayInAppUpdateManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

private const val TAG = "App"

/**
 * Release-only flexible in-app update flow: Play Core needs the Play Store
 * connection, so the ViewModel is built from the Application context and is
 * disabled for debug builds by default.
 */
private val inAppUpdateViewModelFactory = viewModelFactory {
    initializer {
        val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
            ?: error("Application context is required for InAppUpdateViewModel")
        InAppUpdateViewModel(PlayInAppUpdateManager(application))
    }
}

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
    val updateViewModel: InAppUpdateViewModel = viewModel(factory = inAppUpdateViewModelFactory)
    val updateState by updateViewModel.state.collectAsState()

    // Startup-only trigger: App composes when the 2 s splash hands off, so the
    // check runs once per launch, after the user sees the app rather than
    // competing with the splash.
    LaunchedEffect(Unit) {
        updateViewModel.checkForUpdateOnStartup()
    }
    val updateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        updateViewModel.onUpdateFlowResult(result.resultCode == Activity.RESULT_OK)
    }

    // Re-fetch the catalog and FX table whenever the app returns from the
    // background. App-wide on purpose: the store is shared by every screen, so
    // a resume on Add Models must refresh too.
    //
    // `addObserver` synchronously replays events up to the lifecycle's
    // current state, so this observer ALWAYS receives an ON_RESUME at attach
    // time — replayed when attached while already RESUMED (the usual path:
    // the 2 s splash delays this composition until after the activity has
    // resumed, and every rotation recreates it), or the real cold-start
    // resume when attached earlier. That first one must never refresh: the
    // store's `init` has just kicked off the cold-start fetch, so the first
    // ON_RESUME is skipped unconditionally and only subsequent ones — each
    // a genuine foreground return (or a transient pause like a permission
    // dialog, which the "refresh on every resume" behaviour covers by
    // design) — re-run the fetch.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, selectionStore) {
        var skipNextResume = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (skipNextResume) {
                    skipNextResume = false
                } else {
                    selectionStore.refresh()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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

    InAppUpdateDialog(
        state = updateState,
        onUpdate = {
            (context as? Activity)?.let { activity ->
                updateViewModel.startUpdateFlow(activity, updateLauncher)
            }
        },
        onLater = updateViewModel::onLater,
        onHideDownload = updateViewModel::onHideDownload,
        onRestart = updateViewModel::onRestart,
        onDismissFailure = updateViewModel::onDismissFailure,
        onRetry = updateViewModel::onRetry,
    )
}
