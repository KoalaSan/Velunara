package com.velunara.browser.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn

/**
 * Central motion tokens from the Velunara Motion System package
 * (`motion_tokens.json`): durations for the standard browser transitions.
 * Every animation built from these tokens must honour reduced motion
 * (user toggle in [MotionGate.PREF_REDUCE_MOTION] or the system setting)
 * via [VelunaraMotionSpecs.spec] / [VelunaraMotionSpecs.enter] / [VelunaraMotionSpecs.exit],
 * and looping decorations must pause off-screen or in the background.
 */
object VelunaraMotionTokens {
    const val Fast = 150
    const val Normal = 220
    const val Slow = 300

    const val TabOpen = 260
    const val TabClose = 180
    const val TabSwitch = 220
    const val MenuOpen = 200
    const val MenuClose = 150
    const val SettingsNavigation = 260
    const val DialogOpen = 240
    const val DialogClose = 160
    const val OnboardingNext = 300
    const val ToolbarHide = 180
    const val ToolbarShow = 200
    const val ThemeChange = 220
    const val BookmarkToggle = 180
    const val PullToRefresh = 220
    const val AddressFocus = 200
    const val BottomSheet = 280
    const val DownloadProgress = 150
    const val GestureHint = 600
    const val Snackbar = 200
    const val FindInPage = 180
    const val AiPanel = 280
    const val PrivateMode = 220
}

/** Specs from the Motion System package, adapted to Velunara's reduced-motion gate. */
object VelunaraMotionSpecs {
    fun <T> spec(reduced: Boolean, duration: Int = VelunaraMotionTokens.Normal): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = duration, easing = FastOutSlowInEasing)

    fun enter(reduced: Boolean): EnterTransition = if (reduced) EnterTransition.None else
        fadeIn(tween(VelunaraMotionTokens.Normal)) + scaleIn(
            tween(VelunaraMotionTokens.Normal),
            initialScale = 0.96f,
        )

    fun exit(reduced: Boolean): ExitTransition = if (reduced) ExitTransition.None else
        fadeOut(tween(VelunaraMotionTokens.Fast))
}
