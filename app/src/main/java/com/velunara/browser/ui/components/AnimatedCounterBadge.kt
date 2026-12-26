package com.velunara.browser.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.with
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.velunara.browser.ui.theme.VelunaraText

// AnimatedCounterBadge renders M3 Expressive animated flip numbers for open tabs & download counts.
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AnimatedCounterBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (targetState > initialState) {
                slideInVertically { height -> height } + fadeIn(animationSpec = VelunaraSpring.calm()) with
                slideOutVertically { height -> -height } + fadeOut(animationSpec = VelunaraSpring.calm())
            } else {
                slideInVertically { height -> -height } + fadeIn(animationSpec = VelunaraSpring.calm()) with
                slideOutVertically { height -> height } + fadeOut(animationSpec = VelunaraSpring.calm())
            }
        },
        label = "animatedBadgeCounter"
    ) { targetCount ->
        Text(
            text = "$targetCount",
            style = VelunaraText.badge,
            modifier = modifier
        )
    }
}
