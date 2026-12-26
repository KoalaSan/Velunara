package com.velunara.browser.wallpaper

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.velunara.browser.ui.components.rememberReduceMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** Small original animated backgrounds. The player runs only while this composable is visible. */
@Composable
internal fun VelunaraProceduralWallpaper(
    uri: String,
    dim: Float,
    blur: Float,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val parts = remember(uri) { uri.split(':') }
    val theme = parts.getOrNull(2) ?: "egirl"
    val variant = (parts.getOrNull(3)?.toIntOrNull() ?: 0).coerceIn(0, 4)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val reduceMotion = rememberReduceMotion()
    var started by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
    var phase by remember(uri) { mutableFloatStateOf(0f) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(started, reduceMotion, animate, uri) {
        if (started && animate && !reduceMotion) {
            while (true) {
                phase = (phase + 0.006f) % 1f
                delay(33L)
            }
        }
    }

    val palettes = when (theme) {
        "gothic" -> listOf(
            listOf(0xFF180C1CL, 0xFF4D1736L, 0xFFE36A8BL),
            listOf(0xFF100D1DL, 0xFF34243EL, 0xFFB88CCFL),
            listOf(0xFF0B1118L, 0xFF28303AL, 0xFF9AADB9L),
            listOf(0xFF160E17L, 0xFF493243L, 0xFFDB9BA6L),
            listOf(0xFF0D0B13L, 0xFF322740L, 0xFFD8B4F1L)
        )
        "anime" -> listOf(
            listOf(0xFF141934L, 0xFF634986L, 0xFFF3ACB4L),
            listOf(0xFF0B1532L, 0xFF315C83L, 0xFF9EDCF7L),
            listOf(0xFF251331L, 0xFF994B70L, 0xFFFFBD90L),
            listOf(0xFF101D32L, 0xFF58569AL, 0xFFE7B4F6L),
            listOf(0xFF142430L, 0xFF557F8AL, 0xFFF7D8B1L)
        )
        else -> listOf(
            listOf(0xFF1A0D27L, 0xFF713564L, 0xFFFF83C6L),
            listOf(0xFF150E2AL, 0xFF55347CL, 0xFFCF8AF7L),
            listOf(0xFF211024L, 0xFF793D5AL, 0xFFFFA4D7L),
            listOf(0xFF160E28L, 0xFF453A88L, 0xFFD89AFFL),
            listOf(0xFF221324L, 0xFF844568L, 0xFFFFB8D7L)
        )
    }
    val colors = palettes[variant].map(::Color)
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize().then(if (blur > 0.5f) Modifier.blur(blur.dp) else Modifier)) {
            drawRect(Brush.verticalGradient(listOf(colors[0], colors[1], colors[0])))
            val w = size.width
            val h = size.height
            val middle = Offset(w * (0.50f + 0.025f * sin(phase * 2 * PI).toFloat()), h * 0.38f)
            drawCircle(colors[2].copy(alpha = 0.13f), w * 0.32f, middle)
            drawCircle(colors[2].copy(alpha = 0.88f), w * 0.17f, middle)
            drawCircle(colors[1], w * 0.155f, middle + Offset(w * 0.045f, -h * 0.022f))
            if (theme == "egirl") {
                drawCircle(colors[2].copy(alpha = 0.52f), w * 0.33f, Offset(w * 0.5f, h * 0.38f), style = Stroke(w * 0.006f))
            }
            if (theme == "anime") {
                for (i in 0..8) {
                    val x = i * w / 8f
                    val tower = h * (0.18f + (i * 13 % 5) * 0.025f)
                    drawRect(colors[0].copy(alpha = 0.92f), Offset(x, h - tower), Size(w / 9f, tower))
                    for (j in 0..3) drawCircle(colors[2].copy(alpha = 0.5f), w * 0.005f, Offset(x + w * 0.035f, h - tower + j * h * 0.035f))
                }
            }
            if (theme == "gothic") {
                for (i in 0..4) {
                    val x = (0.05f + i * 0.21f) * w
                    val y = h * (0.78f - (i % 2) * 0.07f)
                    val spire = Path().apply {
                        moveTo(x, h)
                        lineTo(x, y)
                        lineTo(x + w * 0.04f, y - h * 0.12f)
                        lineTo(x + w * 0.08f, y)
                        lineTo(x + w * 0.08f, h)
                        close()
                    }
                    drawPath(spire, colors[0])
                }
            }
            for (i in 0 until 36) {
                val x = (((i * 37 + variant * 17) % 101) / 101f) * w
                val progress = ((i * 19f / 37f + phase * (0.7f + (i % 4) * 0.12f)) % 1f)
                val y = progress * h
                if (theme == "anime") {
                    drawLine(colors[2].copy(alpha = 0.36f), Offset(x, y), Offset(x - w * 0.018f, y + h * 0.025f), w * 0.003f)
                } else {
                    drawCircle(colors[2].copy(alpha = 0.26f + (i % 3) * 0.12f), w * (0.0025f + (i % 3) * 0.001f), Offset(x, y))
                }
            }
        }
        if (dim > 0.01f) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim.coerceIn(0f, 0.9f))))
        }
    }
}
