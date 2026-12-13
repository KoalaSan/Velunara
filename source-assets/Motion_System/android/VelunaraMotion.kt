package com.velunara.motion

import androidx.compose.animation.core.*
import androidx.compose.animation.*

// Integrar en el paquete real; requiere Compose Animation.
object VelunaraMotion {
    const val Fast = 150
    const val Normal = 220
    const val Slow = 300
    fun <T> spec(reduced: Boolean, duration: Int = Normal): FiniteAnimationSpec<T> =
        if (reduced) snap() else tween(durationMillis = duration, easing = FastOutSlowInEasing)
    fun enter(reduced: Boolean): EnterTransition = if (reduced) EnterTransition.None else
        fadeIn(tween(Normal)) + scaleIn(tween(Normal), initialScale = 0.96f)
    fun exit(reduced: Boolean): ExitTransition = if (reduced) ExitTransition.None else fadeOut(tween(Fast))
}
