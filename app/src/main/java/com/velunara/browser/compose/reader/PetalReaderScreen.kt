/*
 * VelunaraReaderScreen.kt
 * Material 3 Expressive Distraction-Free Reader Mode Screen for Velunara Browser.
 * Features:
 * 1. Clean extracted article title, byline, reading time estimate, and body
 * 2. Customizable Reader Themes: Light (Paper), Sepia, Dark (Slate), AMOLED (Pure Black)
 * 3. Customizable Font Size, Line Spacing, and Font Family (Sans, Serif, Monospace)
 * 4. Smooth Predictive Back animation and background blur integration
 */

package com.velunara.browser.compose.reader

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.FilterChip
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.preference.PreferenceManager
import coil.compose.AsyncImage
import com.velunara.browser.predictive.VelunaraPredictiveBackSurface
import com.velunara.browser.predictive.VelunaraScreenWrapper
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.HeaderActionIcon
import com.velunara.browser.ui.components.VelunaraSlider
import com.velunara.browser.ui.containment.VelunaraSheet
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R

enum class ReaderTheme(val title: String, val bg: Color, val text: Color, val surface: Color) {
    SYSTEM("System", Color.Unspecified, Color.Unspecified, Color.Unspecified),
    LIGHT("Paper", Color(0xFFFAF8F5), Color(0xFF1F1F1F), Color(0xFFF0ECE1)),
    SEPIA("Sepia", Color(0xFFF4ECD8), Color(0xFF5B4636), Color(0xFFE8DCBF)),
    DARK("Slate", Color(0xFF1E2124), Color(0xFFE1E2E5), Color(0xFF2C3036)),
    AMOLED("AMOLED", Color(0xFF000000), Color(0xFFE8EAED), Color(0xFF121212))
}

enum class ReaderFont(val title: String, val family: FontFamily) {
    SYSTEM("System", FontFamily.Default),
    SERIF("Serif", FontFamily.Serif),
    SANS("Sans", FontFamily.SansSerif),
    MONO("Mono", FontFamily.Monospace)
}

data class ReaderArticleData(
    val title: String,
    val author: String,
    val domain: String,
    val leadImageUrl: String,
    val contentText: String,
    val wordCount: Int = contentText.split("\\s+".toRegex()).size
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraReaderScreen(
    backgroundSnapshot: ImageBitmap? = null,
    article: ReaderArticleData,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    val appFontState = com.velunara.browser.ui.theme.rememberFontState()

    var selectedTheme by remember {
        val themeName = sp.getString("sp_reader_theme", "SYSTEM") ?: "SYSTEM"
        mutableStateOf(try { ReaderTheme.valueOf(themeName) } catch (e: Exception) { ReaderTheme.SYSTEM })
    }

    var selectedFont by remember {
        val fontName = sp.getString("sp_reader_font", "SERIF") ?: "SERIF"
        mutableStateOf(try { ReaderFont.valueOf(fontName) } catch (e: Exception) { ReaderFont.SERIF })
    }

    var fontSizeSp by remember {
        mutableFloatStateOf(sp.getFloat("sp_reader_font_size", 18f))
    }

    var lineHeightMult by remember {
        mutableFloatStateOf(sp.getFloat("sp_reader_line_height", 1.6f))
    }

    var showAppearanceSheet by remember { mutableStateOf(false) }
    var isTtsActive by remember { mutableStateOf(false) }

    val ttsEngine = remember {
        VelunaraTtsReaderEngine(context)
    }

    DisposableEffect(Unit) {
        onDispose {
            ttsEngine.shutdown()
        }
    }

    val containerBg = when (selectedTheme) {
        ReaderTheme.SYSTEM -> MaterialTheme.colorScheme.background
        else -> selectedTheme.bg
    }

    val contentTextColor = when (selectedTheme) {
        ReaderTheme.SYSTEM -> MaterialTheme.colorScheme.onBackground
        else -> selectedTheme.text
    }

    val subtitleTextColor = when (selectedTheme) {
        ReaderTheme.SYSTEM -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> selectedTheme.text.copy(alpha = 0.7f)
    }

    if (showAppearanceSheet) {
        androidx.activity.compose.BackHandler(enabled = true) {
            showAppearanceSheet = false
        }
    }

    VelunaraPredictiveBackSurface(
        enabled = !showAppearanceSheet,
        onBack = onBack,
    ) {
        VelunaraScreenWrapper(backgroundSnapshot = backgroundSnapshot, isolateGlassWallpaper = false) {
            Scaffold(
                containerColor = if (selectedTheme == ReaderTheme.SYSTEM) Color.Transparent else containerBg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0)
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
                        modifier = Modifier.fillMaxSize(),
                        pageBackground = {
                            if (selectedTheme == ReaderTheme.SYSTEM) {
                                com.velunara.browser.ui.components.VelunaraPageBackground(
                                    pageKey = "reader_page",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(Modifier.fillMaxSize().background(containerBg))
                            }
                        },
                        header = { headerModifier, headerBackdrop ->
                        ExpressiveHeader(
                            modifier = headerModifier,
                            backdrop = headerBackdrop,
                            title = "Reading Mode",
                            subtitle = "${(article.wordCount / 200).coerceAtLeast(1)} min read • ${article.domain}",
                            onBack = onBack,
                            actions = {
                                com.velunara.browser.ui.components.VelunaraOverflowActionRow(
                                    actions = listOf(
                                        com.velunara.browser.ui.components.VelunaraOverflowAction(
                                            id = "listen",
                                            label = "Listen Aloud",
                                            icon = if (isTtsActive && ttsEngine.isSpeaking) Icons.Rounded.VolumeUp else Icons.Rounded.Headphones,
                                            onClick = {
                                                if (!isTtsActive) {
                                                    ttsEngine.loadText("${article.title}. ${article.contentText}")
                                                    isTtsActive = true
                                                    ttsEngine.play()
                                                } else {
                                                    if (ttsEngine.isSpeaking) ttsEngine.pause() else ttsEngine.play()
                                                }
                                            }
                                        ),
                                        com.velunara.browser.ui.components.VelunaraOverflowAction(
                                            id = "appearance",
                                            label = "Format Appearance",
                                            icon = Icons.Rounded.FormatSize,
                                            onClick = { showAppearanceSheet = true }
                                        ),
                                    )
                                )
                            }
                        )
                        }
                    ) { topInset ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(Modifier.height(topInset))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 12.dp)
                        ) {
                            val readerFontFamily = if (selectedFont == ReaderFont.SYSTEM && appFontState.readerFollowsAppFont) {
                                remember(appFontState) {
                                    com.velunara.browser.ui.theme.VariableFontFactory
                                        .createTypography(appFontState).bodyLarge.fontFamily ?: FontFamily.Default
                                }
                            } else {
                                selectedFont.family
                            }

                            // Article Title
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = readerFontFamily,
                                    fontSize = (fontSizeSp + 8).sp,
                                    lineHeight = ((fontSizeSp + 8) * 1.3f).sp
                                ),
                                // text-overflow-ok: reader headline/byline shown in full
                                color = contentTextColor
                            )

                            Spacer(Modifier.height(10.dp))

                            // Author and Domain metadata
                            if (article.author.isNotBlank() || article.domain.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonOutline,
                                        contentDescription = null,
                                        tint = subtitleTextColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = listOf(article.author, article.domain)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" • "),
                                        style = VelunaraText.caption.copy(
                                            fontStyle = FontStyle.Italic
                                        ),
                                        // text-overflow-ok: reader byline shown in full
                                        color = subtitleTextColor
                                    )
                                }
                            }

                            Spacer(Modifier.height(16.dp))

                            // Lead Image
                            if (article.leadImageUrl.isNotBlank()) {
                                AsyncImage(
                                    model = article.leadImageUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 260.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                )
                                Spacer(Modifier.height(20.dp))
                            }

                            HorizontalDivider(
                                color = subtitleTextColor.copy(alpha = 0.2f),
                                thickness = 1.dp
                            )

                            Spacer(Modifier.height(20.dp))

                            // Article Body Paragraphs
                            val paragraphs = article.contentText
                                .replace("\r\n", "\n")
                                .split(Regex("\n{2,}|\n(?=[A-Z0-9\"'“‘])"))
                                .map { it.trim() }
                                .filter { it.isNotBlank() }

                            paragraphs.forEach { paragraph ->
                                Text(
                                    text = paragraph,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = readerFontFamily,
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = (fontSizeSp * lineHeightMult).sp
                                    ),
                                    color = contentTextColor
                                )
                                Spacer(Modifier.height(16.dp))
                            }

                            Spacer(Modifier.height(96.dp))
                        }
                    }
                    }

                    // Floating TTS Text-to-Speech Player Bar
                    AnimatedVisibility(
                        visible = isTtsActive,
                        enter = slideInVertically { it } + fadeIn(animationSpec = VelunaraSpring.calm()),
                        exit = slideOutVertically { it } + fadeOut(animationSpec = VelunaraSpring.calm()),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                    ) {
                        VelunaraFloatingTtsPlayerBar(
                            engine = ttsEngine,
                            onClose = { isTtsActive = false }
                        )
                    }

                    // Appearance Customization Modal Sheet
                    if (showAppearanceSheet) {
                        VelunaraSheet(onDismissRequest = { showAppearanceSheet = false }) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp, end = 24.dp, bottom = 36.dp, top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.ui_reader_appearance),
                                    style = VelunaraText.sheetTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Theme Selector
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.ui_theme), style = VelunaraText.sectionHeader)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ReaderTheme.values().forEach { theme ->
                                            val isSelected = selectedTheme == theme
                                            val itemColor = if (theme == ReaderTheme.SYSTEM) {
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
                                            } else {
                                                if (isSelected) theme.surface else theme.bg
                                            }
                                            val contentColor = if (theme == ReaderTheme.SYSTEM) {
                                                if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            } else {
                                                theme.text
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = itemColor,
                                                border = null,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clickable {
                                                        selectedTheme = theme
                                                        sp.edit().putString("sp_reader_theme", theme.name).apply()
                                                    }
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        if (isSelected) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Check,
                                                                contentDescription = null,
                                                                tint = contentColor,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = theme.title,
                                                            style = VelunaraText.chip,
                                                            color = contentColor
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Font Family Selector
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(stringResource(R.string.ui_font_family), style = VelunaraText.sectionHeader)
                                    com.velunara.browser.ui.components.VelunaraChoiceButtonGroup(
                                        options = ReaderFont.values().map {
                                            com.velunara.browser.ui.components.VelunaraButtonGroupItem(value = it, label = it.title)
                                        },
                                        selected = selectedFont,
                                        onSelect = { font ->
                                            selectedFont = font
                                            sp.edit().putString("sp_reader_font", font.name).apply()
                                        }
                                    )
                                    if (selectedFont == ReaderFont.SYSTEM) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Follow Velunara app font",
                                                style = VelunaraText.rowSubtitle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            com.velunara.browser.ui.components.VelunaraSwitch(
                                                checked = appFontState.readerFollowsAppFont,
                                                onCheckedChange = {
                                                    com.velunara.browser.ui.theme.VelunaraFontPrefs.setReaderFollowsAppFont(sp, it)
                                                }
                                            )
                                        }
                                    }
                                }

                                // Font Size Slider
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(stringResource(R.string.ui_font_size), style = VelunaraText.sectionHeader)
                                        Text(stringResource(R.string.ui_sp, fontSizeSp.toInt()), style = VelunaraText.value, color = MaterialTheme.colorScheme.primary)
                                    }
                                    VelunaraSlider(
                                        value = fontSizeSp,
                                        onValueChange = {
                                            fontSizeSp = it
                                            sp.edit().putFloat("sp_reader_font_size", it).apply()
                                        },
                                        valueRange = 14f..28f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Line Height Slider
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(stringResource(R.string.ui_line_spacing), style = VelunaraText.sectionHeader)
                                        Text(String.format("%.1fx", lineHeightMult), style = VelunaraText.value, color = MaterialTheme.colorScheme.primary)
                                    }
                                    VelunaraSlider(
                                        value = lineHeightMult,
                                        onValueChange = {
                                            lineHeightMult = it
                                            sp.edit().putFloat("sp_reader_line_height", it).apply()
                                        },
                                        valueRange = 1.2f..2.2f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // Floating Listen / Read Aloud Player Bar
                    AnimatedVisibility(
                        visible = isTtsActive,
                        enter = fadeIn(animationSpec = VelunaraSpring.calm()) + slideInVertically { it },
                        exit = fadeOut(animationSpec = VelunaraSpring.calm()) + slideOutVertically { it },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        VelunaraFloatingTtsPlayerBar(
                            engine = ttsEngine,
                            onClose = { isTtsActive = false }
                        )
                    }
                }
            }
        }
    }
}
