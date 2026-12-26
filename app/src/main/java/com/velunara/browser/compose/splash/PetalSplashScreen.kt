/*
 * VelunaraSplashScreen.kt
 * High-performance, pure procedural code launch animation for Velunara Browser.
 * Inspired by Dolphy's particle stream and Material You background theming:
 * - One-time launch per app process/cold-start.
 * - Dynamic Material You background gradient & radial glow that harmonizes
 *   with the system/app MaterialTheme colorScheme (Light / Dark / AMOLED).
 * - Procedural web, privacy & security glyph stream with glowing headline.
 * - Clean brand typography without any app icon.
 * - Hand-off from the system launch splash (cookie + pinwheel, see ic_splash_velunara_animated): the system
 *   splash fades out over this screen while the wordmark and glyph field ease in, so the cookie reads
 *   as "becoming" the title instead of cutting to it.
 */
package com.velunara.browser.compose.splash

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.random.Random

object VelunaraSplashState {
    const val PREF_LAUNCH_STYLE = "sp_launch_style"
    const val PREF_INTRO_ENABLED = "sp_intro_enabled"
    const val PREF_LEGACY_APP_LAUNCH_ANIMATION = "sp_app_launch_animation"
    const val STYLE_INTRO = "intro"
    const val STYLE_QUANTUM = "quantum"

    // In-memory process flag ensuring the splash animation plays only once per cold-start / app process life cycle.
    @Volatile
    var hasShownThisSession: Boolean = false

    // In-memory process flag ensuring the launch ripple effect triggers at most once per cold-start / app process life cycle.
    @Volatile
    var hasTriggeredLaunchRippleThisSession: Boolean = false

    // True while the launch splash is on screen. The bottom nav bar watches this and stays hidden until the splash is done.
    @JvmField
    val splashActive = androidx.compose.runtime.mutableStateOf(false)

    @JvmStatic
    fun normalizeLaunchStyle(value: String?): String =
        if (value.equals(STYLE_INTRO, ignoreCase = true)) STYLE_INTRO else STYLE_QUANTUM

    /**
     * One-time migration from legacy boolean [PREF_LEGACY_APP_LAUNCH_ANIMATION] to [PREF_LAUNCH_STYLE]:
     * true -> [STYLE_QUANTUM], false -> [STYLE_INTRO]. Defaults to [STYLE_QUANTUM] on fresh installs.
     */
    @JvmStatic
    fun migrateLaunchStyleIfNeeded(sp: android.content.SharedPreferences): String {
        if (sp.contains(PREF_LAUNCH_STYLE)) {
            return normalizeLaunchStyle(sp.getString(PREF_LAUNCH_STYLE, STYLE_QUANTUM))
        }
        val migrated = if (sp.getBoolean(PREF_LEGACY_APP_LAUNCH_ANIMATION, true)) {
            STYLE_QUANTUM
        } else {
            STYLE_INTRO
        }
        sp.edit().putString(PREF_LAUNCH_STYLE, migrated).apply()
        return migrated
    }

    @JvmStatic
    fun resolveLaunchStyle(sp: android.content.SharedPreferences): String =
        migrateLaunchStyleIfNeeded(sp)

    // User toggle: play the welcome/launch animation at all (Settings > App Icon & animations).
    @JvmStatic
    fun isIntroEnabled(sp: android.content.SharedPreferences): Boolean =
        sp.getBoolean(PREF_INTRO_ENABLED, true)

    // True only when the intro is enabled, the selected launch style is Quantum and the splash has not yet shown in this process session.
    @JvmStatic
    fun shouldPlayLaunchSplash(sp: android.content.SharedPreferences): Boolean =
        isIntroEnabled(sp) && resolveLaunchStyle(sp) == STYLE_QUANTUM && !hasShownThisSession
}

private data class VelunaraWebGlyph(
    val iconIndex: Int,
    val xFraction: Float,
    val startFraction: Float,
    val speed: Float,
    val sizeDp: Int,
    val alpha: Float
)

// Curated web, browsing & privacy icon set for Velunara
private val webGlyphIcons = listOf(
    Icons.Rounded.Language,
    Icons.Rounded.Shield,
    Icons.Rounded.Lock,
    Icons.Rounded.AutoAwesome,
    Icons.Rounded.Bolt,
    Icons.Rounded.Tab,
    Icons.Rounded.Spa,
    Icons.Rounded.Public,
    Icons.Rounded.TravelExplore,
    Icons.Rounded.VpnLock,
    Icons.Rounded.Security,
    Icons.Rounded.Cookie,
    Icons.Rounded.Terminal,
    Icons.Rounded.Bookmarks
)

@Composable
fun VelunaraSplashScreen(
    onSplashComplete: () -> Unit,
    modifier: Modifier = Modifier,
    durationMs: Long = 900L,
    markSessionShown: Boolean = true
) {
    // Reduced motion (user toggle or system setting): never hold the user on the splash.
    val effectiveDurationMs = if (com.velunara.browser.motion.MotionGate.isReduceMotion(LocalContext.current)) 0L else durationMs
    LaunchedEffect(Unit) {
        delay(effectiveDurationMs)
        if (markSessionShown) {
            VelunaraSplashState.hasShownThisSession = true
        }
        onSplashComplete()
    }

    VelunaraSplashContent(modifier = modifier)
}

@Composable
fun VelunaraWebGlyphField(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    glyphCount: Int = 110,
    columns: Int = 14
) {
    val painters = webGlyphIcons.map { rememberVectorPainter(it) }

    val infiniteTransition = rememberInfiniteTransition(label = "velunara_glyphs_loop")
    val progressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glyphs_progress"
    )

    val glyphs = remember(glyphCount, columns) {
        val random = Random(1337)
        List(glyphCount) { index ->
            val column = index % columns
            VelunaraWebGlyph(
                iconIndex = random.nextInt(webGlyphIcons.size),
                xFraction = ((column + 0.5f) / columns.toFloat()) + random.nextFloat() * 0.04f - 0.02f,
                startFraction = random.nextFloat() * 1.35f,
                speed = 0.28f + random.nextFloat() * 0.55f,
                sizeDp = 12 + random.nextInt(12),
                alpha = 0.10f + random.nextFloat() * 0.35f
            )
        }
    }

    val density = LocalDensity.current
    Canvas(modifier = modifier) {
        val progress = progressState.value
        val widthPx = size.width
        val heightPx = size.height
        if (widthPx <= 0f || heightPx <= 0f) return@Canvas

        for (i in 0 until glyphs.size) {
            val glyph = glyphs[i]
            val x = widthPx * glyph.xFraction
            val yProgress = (glyph.startFraction + progress * glyph.speed) % 1.35f
            val y = heightPx * yProgress - heightPx * 0.15f
            val sizePx = with(density) { glyph.sizeDp.dp.toPx() }
            val painter = painters[glyph.iconIndex]

            translate(left = x, top = y) {
                with(painter) {
                    draw(
                        size = Size(sizePx, sizePx),
                        alpha = glyph.alpha,
                        colorFilter = ColorFilter.tint(accentColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun VelunaraSplashContent(
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = colorScheme.primary
    val backgroundColor = colorScheme.background
    val isDark = isSystemInDarkTheme() || backgroundColor == Color.Black || (colorScheme.surface.red + colorScheme.surface.green + colorScheme.surface.blue) < 1.5f

    // Entrance, timed with the system splash dissolving over this screen: the wordmark springs up from
    // slightly smaller and fades in just after the cookie starts to fade, the glyph field/glow follow.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val contentScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.78f,
        animationSpec = VelunaraSpring.calm(),
        label = "splash_scale"
    )
    val titleAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = VelunaraSpring.calm(),
        label = "splash_title_alpha"
    )
    val ambientAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = VelunaraSpring.calm(),
        label = "splash_ambient_alpha"
    )

    // Breathing pulse for ambient glow
    val infiniteTransition = rememberInfiniteTransition(label = "velunara_ambient_pulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_glow"
    )

    // Solid, 100% opaque Material You background gradient inspired by Dolphy & M3 Dynamic Color
    val backgroundTop = if (isDark) {
        if (backgroundColor == Color.Black) Color.Black else colorScheme.surface
    } else {
        colorScheme.surface
    }
    val backgroundMid = if (isDark) {
        if (backgroundColor == Color.Black) Color(0xFF0A0A0A) else colorScheme.surfaceContainer
    } else {
        colorScheme.surfaceContainer
    }
    val backgroundBottom = if (isDark) {
        if (backgroundColor == Color.Black) Color.Black else colorScheme.surfaceContainerLowest
    } else {
        colorScheme.surfaceContainerLow
    }

    val textColor = if (isDark) Color.White else colorScheme.onBackground
    val subtitleColor = if (isDark) Color.White.copy(alpha = 0.72f) else colorScheme.onSurfaceVariant
    val context = LocalContext.current
    val titleFontFamily = remember(context) {
        com.velunara.browser.ui.theme.VelunaraFontHelper.getAppFontFamily(context, weight = 700)
    }
    val subtitleFontFamily = remember(context) {
        com.velunara.browser.ui.theme.VelunaraFontHelper.getAppFontFamily(context, weight = 400)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(backgroundTop, backgroundMid, backgroundBottom)
                )
            )
    ) {
        // Procedural Web Glyph Particle Stream
        VelunaraWebGlyphField(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = ambientAlpha },
            accentColor = accentColor
        )

        // Radial ambient backdrop glow using Material You primary color
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = ambientAlpha }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.18f * pulseGlow else 0.10f * pulseGlow),
                            Color.Transparent
                        ),
                        radius = 800f
                    )
                )
        )

        // Center Brand Typography without any app icon
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = contentScale
                    scaleY = contentScale
                    alpha = titleAlpha
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Glowing Brand Headline
            Text(
                text = "Velunara",
                color = textColor,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                fontFamily = titleFontFamily,
                style = TextStyle(
                    fontFamily = titleFontFamily,
                    shadow = Shadow(
                        color = accentColor.copy(alpha = if (isDark) 0.85f * pulseGlow else 0.40f * pulseGlow),
                        offset = Offset(0f, 4f),
                        blurRadius = 32f
                    )
                )
            )

            Spacer(Modifier.height(8.dp))

            // Subtitle Tagline
            Text(
                text = "Personal Window to the Web",
                fontFamily = subtitleFontFamily,
                style = VelunaraText.pageSubtitle.copy(
                    fontFamily = subtitleFontFamily,
                    letterSpacing = 0.5.sp
                ),
                color = subtitleColor,
            )
        }
    }
}
