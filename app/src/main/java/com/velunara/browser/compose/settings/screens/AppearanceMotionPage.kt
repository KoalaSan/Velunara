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
import com.velunara.browser.ui.theme.VelunaraText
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
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import androidx.compose.runtime.saveable.rememberSaveable
import com.velunara.browser.ui.theme.ThemeReveal

@Composable
fun AppearanceMotionPage(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    onNavigateToAppIcon: () -> Unit = {},
    viewModel: AppearanceSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val expressiveBgShapes by viewModel.expressiveBgShapes.collectAsStateWithLifecycle()
    val bgShapeChangeMode by viewModel.bgShapeChangeMode.collectAsStateWithLifecycle()
    val bgShapeRotationMin by viewModel.bgShapeRotationMin.collectAsStateWithLifecycle()
    val highRefreshRate by viewModel.highRefreshRate.collectAsStateWithLifecycle()
    val motionBlurEnabled by viewModel.motionBlurEnabled.collectAsStateWithLifecycle()
    val motionBlurScale by viewModel.motionBlurScale.collectAsStateWithLifecycle()
    val onExpressiveBgShapesChange: (Boolean) -> Unit = viewModel::setExpressiveBgShapes
    val onBgShapeChangeModeChange: (String) -> Unit = viewModel::setBgShapeChangeMode
    val onBgShapeRotationMinChange: (Int) -> Unit = viewModel::setBgShapeRotationMin
    val onHighRefreshRateChange: (Boolean) -> Unit = viewModel::setHighRefreshRate
    val onMotionBlurEnabledChange: (Boolean) -> Unit = viewModel::setMotionBlurEnabled
    val onMotionBlurScaleChange: (Float) -> Unit = viewModel::setMotionBlurScale

    val maxDetectedRefreshRate = remember(context) {
        VelunaraHighRefreshRateManager.getMaxSupportedRefreshRate(context)
    }

    var showMorphingShapesExplainer by remember { mutableStateOf(false) }
    var showMotionBlurExplainer by remember { mutableStateOf(false) }

    AppearanceSubPageScaffold(
        title = stringResource(R.string.ap_motion_performance),
        subtitle = stringResource(R.string.ap_motion_performance_desc),
        pageSeed = "appearance_motion",
        onBack = onBack,
        modifier = modifier,
        overlay = {
            VelunaraFeatureExplainerDialog(
                visible = showMorphingShapesExplainer,
                onDismissRequest = { showMorphingShapesExplainer = false },
                feature = VelunaraExplainerFeature(
                    type = ExplainerFeatureType.EXPRESSIVE_MORPHING_SHAPES,
                    title = stringResource(R.string.settings_motion_shapes_title),
                    badge = stringResource(R.string.settings_motion_shapes_badge),
                    subtitle = stringResource(R.string.settings_motion_shapes_subtitle),
                    bullets = listOf(
                        "Real-time polygonal morphing powered by AndroidX Graphics Shapes.",
                        "Smooth cubic Bézier corner interpolation with adaptive breathing cycles.",
                        "Automatically paused during battery saver or low power states.",
                        "Fully tinted dynamically according to your active Material You color style."
                    ),
                    icon = Icons.Rounded.BubbleChart,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary
                )
            )

            VelunaraFeatureExplainerDialog(
                visible = showMotionBlurExplainer,
                onDismissRequest = { showMotionBlurExplainer = false },
                feature = VelunaraExplainerFeature(
                    type = ExplainerFeatureType.MOTION_BLUR,
                    title = stringResource(R.string.settings_motion_blur_title),
                    badge = stringResource(R.string.settings_motion_blur_badge),
                    subtitle = stringResource(R.string.settings_motion_blur_subtitle),
                    bullets = listOf(
                        "GPU-accelerated directional RenderEffect velocity smearing on fast list/grid flings.",
                        "Calibrated to your screen's peak refresh rate (up to 120Hz/144Hz).",
                        "Scalable blur intensity multiplier from 0.5x to 2.5x.",
                        "Adaptive frame pacing ensures 60+ FPS without dropped scroll frames."
                    ),
                    icon = Icons.Rounded.Speed,
                    iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) {
        VelunaraSettingsSection(
            title = stringResource(R.string.ui_display_performance),
            icon = Icons.Rounded.Speed,
            cardId = "appearance_refresh",
            targetHighlightId = targetHighlightItemId,
            onInfoClick = { showMotionBlurExplainer = true }
        ) {
            com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                title = stringResource(R.string.ui_high_refresh_rate_120hz),
                subtitle = stringResource(R.string.ui_force_120hz_144hz_peak_display, maxDetectedRefreshRate.toInt()),
                icon = Icons.Rounded.Speed,
                checked = highRefreshRate,
                position = com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP,
                onCheckedChange = { newValue ->
                    onHighRefreshRateChange(newValue)
                    (context as? Activity)?.let { act ->
                        if (newValue) {
                            VelunaraHighRefreshRateManager.applyHighRefreshRate(act)
                        } else {
                            VelunaraHighRefreshRateManager.resetRefreshRate(act)
                        }
                    }
                }
            )

            com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                title = stringResource(R.string.ui_motion_blur),
                subtitle = stringResource(R.string.ui_motion_blur_subtitle),
                iconRes = com.velunara.browser.R.drawable.rounded_settings_motion_mode_24,
                checked = motionBlurEnabled,
                position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                onCheckedChange = onMotionBlurEnabledChange
            )

            com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                title = stringResource(R.string.settings_app_icon_intro_title),
                subtitle = stringResource(R.string.settings_app_icon_intro_desc),
                position = com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM,
                onClick = onNavigateToAppIcon,
                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) }
            )

            AnimatedVisibility(
                visible = motionBlurEnabled,
                enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()),
                exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
            ) {
                com.velunara.browser.ui.containment.VelunaraHeroCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                stringResource(R.string.ui_motion_blur_amount),
                                style = VelunaraText.sectionHeader,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                String.format(androidx.compose.ui.platform.LocalConfiguration.current.locales[0], "%.1fx", motionBlurScale),
                                style = VelunaraText.value,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        VelunaraSlider(
                            value = motionBlurScale,
                            onValueChange = onMotionBlurScaleChange,
                            valueRange = 0.5f..2.5f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Ambient morphing background shapes (moved here from the old Layout section)
        VelunaraSettingsSection(
            title = stringResource(R.string.ui_m3_expressive_morphing_shapes),
            iconRes = com.velunara.browser.R.drawable.layers_filled,
            cardId = "appearance_expressive_shapes",
            targetHighlightId = targetHighlightItemId,
            onInfoClick = { showMorphingShapesExplainer = true }
        ) {
            // Material 3 Expressive Background Morphing Shapes Toggle
            com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                title = stringResource(R.string.ui_m3_expressive_morphing_shapes),
                subtitle = stringResource(R.string.ui_display_ambient_morphing_background_sh),
                icon = Icons.Rounded.BubbleChart,
                checked = expressiveBgShapes,
                position = if (expressiveBgShapes) com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP else com.velunara.browser.ui.containment.VelunaraGroupPosition.SINGLE,
                onCheckedChange = onExpressiveBgShapesChange
            )

            AnimatedVisibility(
                visible = expressiveBgShapes,
                enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()),
                exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
            ) {
                com.velunara.browser.ui.containment.VelunaraHeroCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.ui_shape_change_mode),
                            style = VelunaraText.sectionHeader,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        ExpressiveButtonGroup(
                            items = listOf(
                                ExpressiveSegmentItem(id = "ALWAYS", label = "Always", icon = Icons.Rounded.Autorenew),
                                ExpressiveSegmentItem(id = "PERIODIC", label = "Periodically", icon = Icons.Rounded.Schedule)
                            ),
                            selectedId = bgShapeChangeMode,
                            onItemSelected = onBgShapeChangeModeChange,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (bgShapeChangeMode == "PERIODIC") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.ui_auto_change_interval),
                                        style = VelunaraText.sectionHeader,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(R.string.ui_min, bgShapeRotationMin),
                                        style = VelunaraText.value,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                VelunaraSlider(
                                    value = bgShapeRotationMin.coerceIn(1, 60).toFloat(),
                                    onValueChange = { newValue ->
                                        val rounded = Math.round(newValue).coerceIn(1, 60)
                                        if (rounded != bgShapeRotationMin) {
                                            onBgShapeRotationMinChange(rounded)
                                        }
                                    },
                                    valueRange = 1f..60f,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
