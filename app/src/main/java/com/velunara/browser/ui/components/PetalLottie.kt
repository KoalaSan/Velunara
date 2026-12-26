package com.velunara.browser.ui.components

import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.velunara.browser.R

// Reusable Lottie animation wrapper for Velunara Browser. Loads a raw resource JSON Lottie file and plays it with optional looping.
@Composable
fun VelunaraLottieAnimation(
    @RawRes resId: Int,
    modifier: Modifier = Modifier,
    iterations: Int = LottieConstants.IterateForever,
    speed: Float = 1f,
    restartOnPlay: Boolean = false,
    isPlaying: Boolean = true
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(resId))
    // Respect the Reduce animations toggle and the system animator setting: hold the first frame.
    val reduceMotion = com.velunara.browser.motion.MotionGate.isReduceMotion(LocalContext.current)
    val progress by animateLottieCompositionAsState(
        composition = composition,
        iterations = iterations,
        speed = speed,
        restartOnPlay = restartOnPlay,
        isPlaying = isPlaying && !reduceMotion
    )
    LottieAnimation(
        composition = composition,
        progress = { progress },
        modifier = modifier
    )
}

// Infinite-loop orbital loading animation.
@Composable
fun VelunaraLoadingLottie(modifier: Modifier = Modifier) {
    VelunaraLottieAnimation(
        resId = R.raw.lottie_loading,
        modifier = modifier,
        iterations = LottieConstants.IterateForever
    )
}

// Gentle floating empty-tabs illustration (loops).
@Composable
fun VelunaraEmptyTabsLottie(modifier: Modifier = Modifier) {
    VelunaraLottieAnimation(
        resId = R.raw.lottie_empty_tabs,
        modifier = modifier,
        iterations = LottieConstants.IterateForever
    )
}

// Bouncy shield entrance for welcome screen (plays once).
@Composable
fun VelunaraWelcomeLottie(modifier: Modifier = Modifier) {
    VelunaraLottieAnimation(
        resId = R.raw.lottie_welcome,
        modifier = modifier,
        iterations = 1
    )
}

// Check success animation (plays once).
@Composable
fun VelunaraSuccessLottie(modifier: Modifier = Modifier) {
    VelunaraLottieAnimation(
        resId = R.raw.lottie_success,
        modifier = modifier,
        iterations = 1
    )
}

// Pulsing search magnifying glass (loops).
@Composable
fun VelunaraSearchLottie(modifier: Modifier = Modifier) {
    VelunaraLottieAnimation(
        resId = R.raw.lottie_search,
        modifier = modifier,
        iterations = LottieConstants.IterateForever
    )
}
