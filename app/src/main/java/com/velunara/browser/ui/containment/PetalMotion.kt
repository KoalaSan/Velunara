package com.velunara.browser.ui.containment

import com.velunara.browser.ui.components.VelunaraSpring

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale

object VelunaraMotion {
    // Live "Motion Duration Scale" (set by the theme). 2.0 = twice as slow, 0.5 = twice as fast.
    @Volatile
    var timeScale: Float = 1f

    private val s: Float get() = timeScale.coerceIn(0.25f, 3f)
    private fun st(stiffness: Float) = stiffness / (s * s)

    const val Quick = 160
    const val Standard = 300
    const val Emphasized = 440

    fun <T> spatialFast(): FiniteAnimationSpec<T> = VelunaraSpring.quick()
    fun <T> spatialDefault(): FiniteAnimationSpec<T> = VelunaraSpring.calm()
    fun <T> spatialSlow(): FiniteAnimationSpec<T> = VelunaraSpring.calm()
    fun <T> effectsFast(): FiniteAnimationSpec<T> = VelunaraSpring.calm()
    fun <T> effectsDefault(): FiniteAnimationSpec<T> = VelunaraSpring.calm()
    fun <T> effectsSlow(): FiniteAnimationSpec<T> = VelunaraSpring.calm()

    fun forwardEnter(): EnterTransition = fadeIn(effectsDefault()) + slideInHorizontally(spatialDefault()) { it / 10 } + scaleIn(spatialFast(), initialScale = 0.96f)
    fun forwardExit(): ExitTransition = fadeOut(effectsFast()) + scaleOut(effectsDefault(), targetScale = 0.985f)
    fun backEnter(): EnterTransition = fadeIn(effectsDefault()) + slideInHorizontally(spatialDefault()) { -it / 12 } + scaleIn(spatialFast(), initialScale = 0.96f)
    fun backExit(): ExitTransition = fadeOut(effectsFast()) + slideOutHorizontally(spatialDefault()) { it / 12 } + scaleOut(effectsDefault(), targetScale = 0.985f)

    fun quickTween(): FiniteAnimationSpec<Float> = VelunaraSpring.quick()
    fun standardTween(): FiniteAnimationSpec<Float> = VelunaraSpring.calm()
    fun emphasizedTween(): FiniteAnimationSpec<Float> = VelunaraSpring.calm()
}

@Composable
fun Modifier.velunaraPressScale(interactionSource: MutableInteractionSource, targetScale: Float = 0.97f): Modifier {
    val scale = com.velunara.browser.ui.components.rememberVelunaraPressScale(interactionSource, targetScale)
    return scale(scale)
}

@Composable
fun Modifier.velunaraBounceClickable(enabled: Boolean = true, targetScale: Float = 0.97f, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    return velunaraPressScale(source, targetScale).clickable(source, ripple(), enabled, onClick = onClick)
}
