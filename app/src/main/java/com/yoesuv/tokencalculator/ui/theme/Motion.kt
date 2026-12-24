package com.yoesuv.tokencalculator.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween

/**
 * Shared motion tokens — the app's one easing/duration vocabulary so no screen
 * invents its own curve. Curves match the Vite motion tokens:
 * `--ease-out: cubic-bezier(0.23, 1, 0.32, 1)` and
 * `--ease-drawer: cubic-bezier(0.32, 0.72, 0, 1)`.
 *
 * Compose animations already honor the system animator duration scale, so a
 * user with animations off gets a snap without any branch here.
 */
object Motion {

    /** Standard decelerating curve: fast start, soft landing. */
    val EaseOut: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

    /** Drawer/panel curve: leaves quickly, settles with weight. */
    val EaseDrawer: Easing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    /** Row selection feedback (disc morph, container/border colour). */
    const val FeedbackDuration = 140

    /** Blocked-pick notice: grows in above the list, shrinks back out. */
    const val NoticeEnterDuration = 200
    const val NoticeExitDuration = 160

    /** Inline details pane sliding in from the trailing edge. */
    const val PaneEnterDuration = 220
    const val PaneExitDuration = 120

    /** Loading skeleton → list swap. */
    const val CrossfadeDuration = 200

    /** "Show more" blurb expansion in the model details header. */
    const val ExpandDuration = 220

    /** Splash wordmark arriving on the first frame. One settle, never a loop. */
    const val SplashWordmarkInDuration = 280

    /**
     * Splash → app handoff, and it is deliberately exit-lead: the splash leaves
     * first, the app starts coming in 60 ms later. Both surfaces show the same
     * word at different sizes — 28 sp `headlineMedium` centred on the splash,
     * 22 sp `titleLarge` leading in the top bar — so a synchronous crossfade
     * holds two copies of it at partial alpha together, which reads as a
     * double-draw instead of a transition. Overlapping the two fades (rather
     * than running them back to back) is what keeps the wall clock untouched:
     * the handoff must never add wait time to a launch.
     */
    const val HandoffSplashOutDuration = 140
    const val HandoffAppInDuration = 220
    const val HandoffAppInDelay = 60

    /** Tween on the standard [EaseOut] curve, optionally held back. */
    fun <T> out(durationMillis: Int, delayMillis: Int = 0): FiniteAnimationSpec<T> =
        tween(
            durationMillis = durationMillis,
            delayMillis = delayMillis,
            easing = EaseOut,
        )
}
