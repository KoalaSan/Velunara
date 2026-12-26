package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.components.VelunaraSpring

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.icons.imagetoolbox.AutoAwesome
import com.velunara.browser.ui.icons.imagetoolbox.HyperOS
import com.velunara.browser.ui.icons.imagetoolbox.ImageToolboxIcons
import com.velunara.browser.ui.icons.imagetoolbox.ToggleOn
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.theme.layout.UiExperience
import com.velunara.browser.ui.theme.layout.VelunaraLayoutState
import com.velunara.browser.ui.theme.layout.VelunaraLayoutSettings
import com.velunara.browser.ui.theme.layout.VelunaraSwitchType
import com.velunara.browser.ui.theme.layout.VelunaraSliderType
import com.velunara.browser.ui.theme.layout.VelunaraShapeType
import com.velunara.browser.ui.theme.layout.VelunaraContainmentShapeChoice
import com.velunara.browser.ui.theme.layout.VelunaraBadgeShape
import com.velunara.browser.ui.theme.layout.rememberVelunaraLayoutSettings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.preference.PreferenceManager
import androidx.appcompat.app.AppCompatDelegate
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraLanguages
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toArgb
import com.velunara.browser.ui.theme.trackRevealOrigin
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.Card
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.compose.settings.viewmodel.AppearanceSettingsViewModel
import com.velunara.browser.ui.components.*
import com.velunara.browser.ui.theme.*
import com.velunara.browser.unit.VelunaraHighRefreshRateManager
import com.velunara.browser.widget.VelunaraSearchWidgetProvider
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import androidx.compose.runtime.saveable.rememberSaveable
import com.velunara.browser.ui.theme.ThemeReveal
import androidx.compose.ui.graphics.vector.ImageVector
import com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper
import com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper

/**
 * The pages behind the Appearance hub. Each one is a real sub-page ([com.velunara.browser.predictive.VelunaraSubPageHost]):
 * the hub stays composed behind it and the sub-page owns its own predictive back gesture.
 */
enum class AppearanceSubPage(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector
) {
    THEME_COLORS(R.string.ap_theme_colors, R.string.ap_theme_colors_desc, Icons.Rounded.Palette),
    TYPOGRAPHY(R.string.ap_typography, R.string.ap_typography_desc, Icons.Rounded.FontDownload),
    GLASS_BLUR(R.string.ap_glass_blur, R.string.ap_glass_blur_desc, Icons.Rounded.BlurOn),
    LAYOUT_SHAPES(R.string.ap_layout_shapes, R.string.ap_layout_shapes_desc, Icons.Rounded.Category),
    MOTION_PERFORMANCE(R.string.ap_motion_performance, R.string.ap_motion_performance_desc, Icons.Rounded.Speed),
    WIDGETS(R.string.ap_widgets, R.string.ap_widgets_desc, Icons.Rounded.Widgets),
    LANGUAGE(R.string.ap_language, R.string.ap_language_desc, Icons.Rounded.Translate);

    companion object {
        // True for ids that live on the nested Advanced colors page (reached through Theme & Colors).
        fun isAdvancedColorsId(id: String?): Boolean {
            val k = id?.trim()?.lowercase().orEmpty()
            return k.contains("advanced_color") || k.contains("mix") || k.contains("custom_palette")
        }

        /**
         * Maps a settings-search / featured-carousel highlight id to the page that holds it, so a deep
         * link opens the right page first and the card is then highlighted there.
         */
        fun forHighlightId(id: String?): AppearanceSubPage? {
            val k = id?.trim()?.lowercase().orEmpty()
            if (k.isEmpty()) return null
            return when {
                isAdvancedColorsId(k) -> THEME_COLORS
                k.contains("motion") || k.contains("refresh") || k.contains("morph") ||
                    k.contains("expressive_shapes") -> MOTION_PERFORMANCE
                k.contains("glass") || k.contains("blur") -> GLASS_BLUR
                k.contains("layout") || k.contains("containment") || k.contains("button_shape") ||
                    k.contains("selection_toolbar") || k.contains("tab_bar") -> LAYOUT_SHAPES
                k.contains("font") || k.contains("typograph") -> TYPOGRAPHY
                k.contains("widget") -> WIDGETS
                k.contains("language") -> LANGUAGE
                k.contains("theme") || k.contains("amoled") || k.contains("dynamic_color") ||
                    k.contains("color") || k.contains("palette") -> THEME_COLORS
                else -> null
            }
        }
    }
}

@Composable
fun AppearanceSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    onNavigateToAppIcon: () -> Unit = {},
    viewModel: AppearanceSettingsViewModel = hiltViewModel()
) {
    val reveal = rememberThemeReveal()
    // Same ambient glass wallpaper handling as the Privacy page, so glass chrome keeps its backdrop
    // inside the sub-page layers.
    val ambientWallpaper = LocalVelunaraGlassWallpaper.current
    val wallpaper = ambientWallpaper ?: rememberVelunaraGlassWallpaper()

    // A deep link (search / featured carousel) opens straight into the right page.
    var subPage by rememberSaveable { mutableStateOf(AppearanceSubPage.forHighlightId(targetHighlightItemId)) }
    val startOnAdvanced = remember(targetHighlightItemId) { AppearanceSubPage.isAdvancedColorsId(targetHighlightItemId) }

    val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
    val colorStyle by viewModel.colorStyle.collectAsStateWithLifecycle()
    val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
    val appFont by viewModel.appFont.collectAsStateWithLifecycle()
    val liquidGlassEnabled by viewModel.liquidGlassEnabled.collectAsStateWithLifecycle()
    val floatingTabBar by viewModel.floatingTabBar.collectAsStateWithLifecycle()
    val highRefreshRate by viewModel.highRefreshRate.collectAsStateWithLifecycle()
    val motionBlurEnabled by viewModel.motionBlurEnabled.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val localizedResources = androidx.compose.ui.platform.LocalResources.current
    val summaries = mapOf(
        AppearanceSubPage.THEME_COLORS to buildString {
            append(when (themeConfig) {
                ThemeConfig.FOLLOW_SYSTEM -> localizedResources.getString(R.string.ap_summary_system)
                ThemeConfig.LIGHT -> localizedResources.getString(R.string.ap_summary_light)
                ThemeConfig.DARK -> localizedResources.getString(R.string.ap_summary_dark)
            })
            append(" · ")
            append(if (dynamicColor) "Material You" else colorStyle.label)
        },
        AppearanceSubPage.TYPOGRAPHY to appFont.label,
        AppearanceSubPage.GLASS_BLUR to (if (liquidGlassEnabled) localizedResources.getString(R.string.ap_summary_glass_on) else localizedResources.getString(R.string.ap_summary_glass_off)),
        AppearanceSubPage.LAYOUT_SHAPES to (if (floatingTabBar) localizedResources.getString(R.string.ap_summary_floating_tabs) else localizedResources.getString(R.string.ap_summary_docked_tabs)),
        AppearanceSubPage.MOTION_PERFORMANCE to buildList {
            if (highRefreshRate) add(localizedResources.getString(R.string.ap_summary_high_refresh))
            if (motionBlurEnabled) add(localizedResources.getString(R.string.ap_summary_motion_blur))
        }.joinToString(" · ").ifEmpty { localizedResources.getString(AppearanceSubPage.MOTION_PERFORMANCE.subtitleRes) },
        AppearanceSubPage.WIDGETS to localizedResources.getString(R.string.ap_summary_widgets),
        AppearanceSubPage.LANGUAGE to VelunaraLanguages.findLanguage(appLanguage).displayLabel
    )

    CompositionLocalProvider(LocalVelunaraGlassWallpaper provides wallpaper) {
        Box(modifier = modifier.fillMaxSize().trackRevealOrigin(reveal)) {
            com.velunara.browser.predictive.VelunaraSubPageHost(
                visible = subPage != null,
                onBack = { subPage = null },
                subPage = {
                    when (subPage) {
                        AppearanceSubPage.THEME_COLORS -> AppearanceThemePage(
                            reveal = reveal,
                            onBack = { subPage = null },
                            startOnAdvanced = startOnAdvanced,
                            targetHighlightItemId = targetHighlightItemId
                        )
                        AppearanceSubPage.TYPOGRAPHY -> AppearanceTypographyPage(
                            onBack = { subPage = null },
                            targetHighlightItemId = targetHighlightItemId
                        )
                        AppearanceSubPage.GLASS_BLUR -> AppearanceGlassPage(
                            onBack = { subPage = null },
                            targetHighlightItemId = targetHighlightItemId
                        )
                        AppearanceSubPage.LAYOUT_SHAPES -> AppearanceLayoutPage(
                            onBack = { subPage = null },
                            targetHighlightItemId = targetHighlightItemId
                        )
                        AppearanceSubPage.MOTION_PERFORMANCE -> AppearanceMotionPage(
                            onBack = { subPage = null },
                            targetHighlightItemId = targetHighlightItemId,
                            onNavigateToAppIcon = onNavigateToAppIcon
                        )
                        AppearanceSubPage.WIDGETS -> AppearanceWidgetsPage(
                            onBack = { subPage = null },
                            targetHighlightItemId = targetHighlightItemId
                        )
                        AppearanceSubPage.LANGUAGE -> AppearanceLanguagePage(
                            onBack = { subPage = null },
                            targetHighlightItemId = targetHighlightItemId
                        )
                        null -> Unit
                    }
                },
                parent = {
                    AppearanceSubPageScaffold(
                        title = stringResource(R.string.settings_cat_appearance),
                        subtitle = stringResource(R.string.settings_cat_appearance_desc),
                        pageSeed = "appearance_settings",
                        onBack = onNavigateBack
                    ) {
                        val style = listOf(
                            AppearanceSubPage.THEME_COLORS,
                            AppearanceSubPage.TYPOGRAPHY,
                            AppearanceSubPage.GLASS_BLUR,
                            AppearanceSubPage.LAYOUT_SHAPES
                        )
                        val behavior = listOf(
                            AppearanceSubPage.MOTION_PERFORMANCE,
                            AppearanceSubPage.WIDGETS,
                            AppearanceSubPage.LANGUAGE
                        )
                        VelunaraSettingsSection(title = stringResource(R.string.ap_section_style)) {
                            style.forEachIndexed { index, page ->
                                AppearanceHubRow(
                                    page = page,
                                    summary = summaries[page].orEmpty(),
                                    position = com.velunara.browser.ui.containment.velunaraGroupPositionFor(index, style.size),
                                    onClick = { subPage = page }
                                )
                            }
                        }
                        VelunaraSettingsSection(title = stringResource(R.string.ap_section_app)) {
                            com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                                title = stringResource(R.string.settings_cat_app_icon),
                                subtitle = stringResource(R.string.ap_app_icon_subtitle),
                                position = com.velunara.browser.ui.containment.velunaraGroupPositionFor(0, 1),
                                onClick = onNavigateToAppIcon,
                                leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null) }
                            )
                        }
                        VelunaraSettingsSection(title = stringResource(R.string.ap_section_behavior)) {
                            behavior.forEachIndexed { index, page ->
                                AppearanceHubRow(
                                    page = page,
                                    summary = summaries[page].orEmpty(),
                                    position = com.velunara.browser.ui.containment.velunaraGroupPositionFor(index, behavior.size),
                                    onClick = { subPage = page }
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun AppearanceHubRow(
    page: AppearanceSubPage,
    summary: String,
    position: com.velunara.browser.ui.containment.VelunaraGroupPosition,
    onClick: () -> Unit
) {
    com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
        title = stringResource(page.titleRes),
        subtitle = summary,
        position = position,
        onClick = onClick,
        leadingIcon = { Icon(page.icon, contentDescription = null) }
    )
}
