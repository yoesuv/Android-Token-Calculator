package com.yoesuv.tokencalculator.adaptive

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import androidx.window.layout.WindowLayoutInfo
import androidx.window.layout.WindowMetrics
import androidx.window.layout.WindowMetricsCalculator

/**
 * Everything the adaptive layout needs, observed for the current window:
 * size classes, raw metrics, fold feature, and the resolved layout plan.
 *
 * The visible window size is the actual composed size (already reduced by
 * system bars and the IME), so size classes track what the content truly has.
 * The fold feature is observed through [WindowInfoTracker] and re-emits on
 * every posture change. Posture changes only change the layout plan here —
 * screen state lives in ViewModels and is never touched by this.
 */
@Immutable
data class AppWindowInfo(
    val sizeClass: WindowSizeClass,
    val metrics: AppWindowMetrics,
    val fold: FoldFeature?,
    val plan: AppLayoutPlan,
) {
    val widthDp: Int get() = metrics.widthDp
    val heightDp: Int get() = metrics.heightDp
    val widthPx: Int get() = metrics.widthPx
    val heightPx: Int get() = metrics.heightPx
    val density: Float get() = metrics.density
    val mode: AppLayoutMode get() = plan.mode
    val isStacked: Boolean get() = plan.mode == AppLayoutMode.Stacked
    val isTwoPane: Boolean get() = plan.mode == AppLayoutMode.TwoPane
    val isTabletop: Boolean get() = plan.mode == AppLayoutMode.Tabletop

    /**
     * Height-Compact window: a phone held in landscape, or a narrow window
     * split sideways. There are ~390 dp of height in total, so the stacked
     * phone layout's tall hero and cards must shrink or the content cannot be
     * reached without hiding most of the screen behind scrolling.
     */
    val isShortWindow: Boolean get() = sizeClass.heightSizeClass == HeightSizeClass.Compact
}

private fun Context.activityOrNull(): Activity? {
    var context: Context = this
    while (true) {
        if (context is Activity) return context
        context = (context as? ContextWrapper)?.baseContext ?: return null
    }
}

/**
 * Observes the current fold feature (hinge bounds, orientation, state,
 * occlusion) for the current window. Returns null on non-folding devices.
 * Re-emits on fold/unfold/tabletop/rotation.
 */
@Composable
fun rememberFoldFeature(): FoldFeature? {
    val context = LocalContext.current
    val activity = context.activityOrNull()
    val tracker = remember(context) { WindowInfoTracker.getOrCreate(context) }

    var feature by remember { mutableStateOf<FoldingFeature?>(null) }
    if (activity != null) {
        LaunchedEffect(tracker, activity) {
            // windowLayoutInfo(activity) is the level-0 flow API: it works on
            // every extension runtime and re-emits on fold/unfold/tabletop/
            // rotation, so no WindowSdkExtensions check is needed.
            tracker.windowLayoutInfo(activity).collect { info: WindowLayoutInfo ->
                feature = info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()
            }
        }
    }
    return feature?.let(FoldFeature::from)
}

private fun initialMetrics(context: Context, activity: Activity?): AppWindowMetrics {
    val calculator = WindowMetricsCalculator.getOrCreate()
    val metrics: WindowMetrics = if (activity != null) {
        calculator.computeCurrentWindowMetrics(activity)
    } else {
        calculator.computeCurrentWindowMetrics(context)
    }
    return AppWindowMetrics.from(metrics)
}

/**
 * Provides [AppWindowInfo] to the content: composed window size + observed fold
 * feature + resolved layout plan. Content is not composed until the first real
 * size is known (falls back to window metrics for the very first frame).
 */
@Composable
fun AppWindowInfoProvider(
    content: @Composable (AppWindowInfo) -> Unit,
) {
    val context = LocalContext.current
    val activity = context.activityOrNull()
    val fold = rememberFoldFeature()
    val initial = remember { initialMetrics(context, activity) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val info = remember(sizePx, fold, initial.density) {
        val widthPx = if (sizePx.width > 0) sizePx.width else initial.widthPx
        val heightPx = if (sizePx.height > 0) sizePx.height else initial.heightPx
        val density = initial.density
        val appMetrics = AppWindowMetrics(
            boundsPx = PixelBounds(0, 0, widthPx, heightPx),
            density = density,
        )
        val sizeClass = WindowSizeClass.fromDp(appMetrics.widthDp, appMetrics.heightDp)
        val plan = AppLayoutResolver.resolve(
            widthDp = appMetrics.widthDp,
            heightDp = appMetrics.heightDp,
            widthPx = widthPx,
            heightPx = heightPx,
            density = density,
            fold = fold,
        )
        AppWindowInfo(sizeClass = sizeClass, metrics = appMetrics, fold = fold, plan = plan)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { sizePx = it },
    ) {
        content(info)
    }
}
