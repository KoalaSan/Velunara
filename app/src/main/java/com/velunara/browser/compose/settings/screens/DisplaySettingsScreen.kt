package com.velunara.browser.compose.settings.screens
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.ui.components.scrollMotionBlur

import com.velunara.browser.ui.containment.VelunaraSettingsSection

import androidx.compose.foundation.background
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
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.accessibility.VelunaraAccessibilityEngine
import com.velunara.browser.compose.settings.viewmodel.DisplaySettingsViewModel
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.VelunaraSlider
import com.velunara.browser.ui.components.ScrollFadeRow
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R

@Composable
fun DisplaySettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    viewModel: DisplaySettingsViewModel = hiltViewModel()
) {
    val touchHaptics by viewModel.touchHaptics.collectAsStateWithLifecycle()
    val immersiveFullScreen by viewModel.immersiveFullScreen.collectAsStateWithLifecycle()
    val scrollHaptics by viewModel.scrollHaptics.collectAsStateWithLifecycle()
    val predictiveBack by viewModel.predictiveBack.collectAsStateWithLifecycle()
    val depthBlur by viewModel.depthBlur.collectAsStateWithLifecycle()
    val predictiveBackStyle by viewModel.predictiveBackStyle.collectAsStateWithLifecycle()
    val predictiveBackExitDirection by viewModel.predictiveBackExitDirection.collectAsStateWithLifecycle()
    val fontSizeScale by viewModel.fontSizeScale.collectAsStateWithLifecycle()
    val zoomLevelScale by viewModel.zoomLevelScale.collectAsStateWithLifecycle()
    val forceZoom by viewModel.forceZoom.collectAsStateWithLifecycle()
    val readerModeDetection by viewModel.readerModeDetection.collectAsStateWithLifecycle()
    val caretBrowsing by viewModel.caretBrowsing.collectAsStateWithLifecycle()
    val touchpadSwipeNav by viewModel.touchpadSwipeNav.collectAsStateWithLifecycle()

    val doubleBackExit by viewModel.doubleBackExit.collectAsStateWithLifecycle()
    val openRedirectsInBackground by viewModel.openRedirectsInBackground.collectAsStateWithLifecycle()
    val newMainMenuBeta by viewModel.newMainMenuBeta.collectAsStateWithLifecycle()
    val appleDuoEnabled by viewModel.appleDuoEnabled.collectAsStateWithLifecycle()
    val appleDuoWebsites by viewModel.appleDuoWebsites.collectAsStateWithLifecycle()
    val appleDuoUseSensor by viewModel.appleDuoUseSensor.collectAsStateWithLifecycle()
    val appleDuoManualTilt by viewModel.appleDuoManualTilt.collectAsStateWithLifecycle()
    val appleDuoAutoRecenter by viewModel.appleDuoAutoRecenter.collectAsStateWithLifecycle()
    val appleDuoEyeDistance by viewModel.appleDuoEyeDistance.collectAsStateWithLifecycle()
    val appleDuoBlurSpread by viewModel.appleDuoBlurSpread.collectAsStateWithLifecycle()
    val appleDuoDarkening by viewModel.appleDuoDarkening.collectAsStateWithLifecycle()
    val appleDuoCurrentTilt by viewModel.appleDuoCurrentTilt.collectAsStateWithLifecycle()
    val appleDuoCurrentHinge by viewModel.appleDuoCurrentHinge.collectAsStateWithLifecycle()
    val appleDuoHasSensor by viewModel.appleDuoHasSensor.collectAsStateWithLifecycle()

    DisplaySettingsScreenContent(
        touchHaptics = touchHaptics,
        immersiveFullScreen = immersiveFullScreen,
        scrollHaptics = scrollHaptics,
        predictiveBack = predictiveBack,
        depthBlur = depthBlur,
        predictiveBackStyle = predictiveBackStyle,
        predictiveBackExitDirection = predictiveBackExitDirection,
        fontSizeScale = fontSizeScale,
        zoomLevelScale = zoomLevelScale,
        forceZoom = forceZoom,
        readerModeDetection = readerModeDetection,
        caretBrowsing = caretBrowsing,
        touchpadSwipeNav = touchpadSwipeNav,
        doubleBackExit = doubleBackExit,
        openRedirectsInBackground = openRedirectsInBackground,
        newMainMenuBeta = newMainMenuBeta,
        appleDuoEnabled = appleDuoEnabled,
        appleDuoWebsites = appleDuoWebsites,
        appleDuoUseSensor = appleDuoUseSensor,
        appleDuoManualTilt = appleDuoManualTilt,
        appleDuoAutoRecenter = appleDuoAutoRecenter,
        appleDuoEyeDistance = appleDuoEyeDistance,
        appleDuoBlurSpread = appleDuoBlurSpread,
        appleDuoDarkening = appleDuoDarkening,
        appleDuoCurrentTilt = appleDuoCurrentTilt,
        appleDuoCurrentHinge = appleDuoCurrentHinge,
        appleDuoHasSensor = appleDuoHasSensor,
        onTouchHapticsChange = viewModel::setTouchHaptics,
        onImmersiveFullScreenChange = viewModel::setImmersiveFullScreen,
        onScrollHapticsChange = viewModel::setScrollHaptics,
        onHapticsChange = viewModel::setHaptics,
        onPredictiveBackChange = viewModel::setPredictiveBack,
        onDepthBlurChange = viewModel::setDepthBlur,
        onPredictiveBackStyleChange = viewModel::setPredictiveBackStyle,
        onPredictiveBackExitDirectionChange = viewModel::setPredictiveBackExitDirection,
        onFontSizeScaleChange = viewModel::setFontSizeScale,
        onZoomLevelScaleChange = viewModel::setZoomLevelScale,
        onForceZoomChange = viewModel::setForceZoom,
        onReaderModeDetectionChange = viewModel::setReaderModeDetection,
        onCaretBrowsingChange = viewModel::setCaretBrowsing,
        onTouchpadSwipeNavChange = viewModel::setTouchpadSwipeNav,
        onDoubleBackExitChange = viewModel::setDoubleBackExit,
        onOpenRedirectsInBackgroundChange = viewModel::setOpenRedirectsInBackground,
        onNewMainMenuBetaChange = viewModel::setNewMainMenuBeta,
        onAppleDuoEnabledChange = viewModel::setAppleDuoEnabled,
        onAppleDuoWebsitesChange = viewModel::setAppleDuoWebsites,
        onAppleDuoUseSensorChange = viewModel::setAppleDuoUseSensor,
        onAppleDuoManualTiltChange = viewModel::setAppleDuoManualTilt,
        onAppleDuoAutoRecenterChange = viewModel::setAppleDuoAutoRecenter,
        onAppleDuoEyeDistanceChange = viewModel::setAppleDuoEyeDistance,
        onAppleDuoBlurSpreadChange = viewModel::setAppleDuoBlurSpread,
        onAppleDuoDarkeningChange = viewModel::setAppleDuoDarkening,
        onAppleDuoRecalibrate = viewModel::recalibrateAppleDuo,
        onNavigateBack = onNavigateBack,
        targetHighlightItemId = targetHighlightItemId,
        modifier = modifier
    )
}

@Composable
fun DisplaySettingsScreenContent(
    touchHaptics: Boolean,
    immersiveFullScreen: Boolean = false,
    scrollHaptics: Boolean,
    predictiveBack: Boolean,
    depthBlur: Boolean,
    predictiveBackStyle: com.velunara.browser.predictive.VelunaraBackStyle,
    predictiveBackExitDirection: com.velunara.browser.predictive.VelunaraBackExitDirection,
    fontSizeScale: Float,
    zoomLevelScale: Float,
    forceZoom: Boolean,
    readerModeDetection: Boolean,
    caretBrowsing: Boolean,
    touchpadSwipeNav: Boolean,
    doubleBackExit: Boolean,
    openRedirectsInBackground: Boolean = false,
    newMainMenuBeta: Boolean = false,
    appleDuoEnabled: Boolean,
    appleDuoWebsites: Boolean,
    appleDuoUseSensor: Boolean,
    appleDuoManualTilt: Float,
    appleDuoAutoRecenter: Boolean,
    appleDuoEyeDistance: Float,
    appleDuoBlurSpread: Float,
    appleDuoDarkening: Float,
    appleDuoCurrentTilt: Float,
    appleDuoCurrentHinge: Float,
    appleDuoHasSensor: Boolean,
    onTouchHapticsChange: (Boolean) -> Unit,
    onImmersiveFullScreenChange: (Boolean) -> Unit = {},
    onScrollHapticsChange: (Boolean) -> Unit,
    onHapticsChange: ((Boolean) -> Unit)? = null,
    onPredictiveBackChange: (Boolean) -> Unit,
    onDepthBlurChange: (Boolean) -> Unit,
    onPredictiveBackStyleChange: (com.velunara.browser.predictive.VelunaraBackStyle) -> Unit,
    onPredictiveBackExitDirectionChange: (com.velunara.browser.predictive.VelunaraBackExitDirection) -> Unit,
    onFontSizeScaleChange: (Float) -> Unit,
    onZoomLevelScaleChange: (Float) -> Unit,
    onForceZoomChange: (Boolean) -> Unit,
    onReaderModeDetectionChange: (Boolean) -> Unit,
    onCaretBrowsingChange: (Boolean) -> Unit,
    onTouchpadSwipeNavChange: (Boolean) -> Unit,
    onDoubleBackExitChange: (Boolean) -> Unit,
    onOpenRedirectsInBackgroundChange: (Boolean) -> Unit = {},
    onNewMainMenuBetaChange: (Boolean) -> Unit = {},
    onAppleDuoEnabledChange: (Boolean) -> Unit,
    onAppleDuoWebsitesChange: (Boolean) -> Unit,
    onAppleDuoUseSensorChange: (Boolean) -> Unit,
    onAppleDuoManualTiltChange: (Float) -> Unit,
    onAppleDuoAutoRecenterChange: (Boolean) -> Unit,
    onAppleDuoEyeDistanceChange: (Float) -> Unit,
    onAppleDuoBlurSpreadChange: (Float) -> Unit,
    onAppleDuoDarkeningChange: (Float) -> Unit,
    onAppleDuoRecalibrate: () -> Unit,
    onNavigateBack: () -> Unit,
    targetHighlightItemId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAppleDuoExplainer by remember { mutableStateOf(false) }

    val experimentalHighlightIds = remember {
        listOf(
            "display_experimental",
            "display_touchpad_swipe",
            "display_reader_mode",
            "display_double_back",
            "display_caret_browsing",
            "apple_duo",
            "display_apple_duo",
            "experimental_open_redirects",
            "experimental_new_main_menu",
            "misc_new_main_menu",
        )
    }
    var experimentalExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(targetHighlightItemId) {
        val target = targetHighlightItemId?.trim()?.lowercase().orEmpty()
        if (target.isNotEmpty() && experimentalHighlightIds.any { id ->
                id == target || target.contains(id) || id.contains(target)
            }
        ) {
            experimentalExpanded = true
        }
    }

    VelunaraFeatureExplainerDialog(
        visible = showAppleDuoExplainer,
        onDismissRequest = { showAppleDuoExplainer = false },
        feature = VelunaraExplainerFeature(
            type = ExplainerFeatureType.APPLE_DUO,
            title = "Apple Duo (BETA)",
            badge = "BETA",
            subtitle = "3D Dual-Pane Frosted Glass Folding",
            bullets = listOf(
                "Simulates a dual-screen foldable device with dynamic real-time perspective depth.",
                "Real-time frosted glass blur and specular lighting across the central fold seam.",
                "Responds to 6DoF gyroscope sensor motion tracking or customizable manual touch tilt.",
                "Zero battery overhead when browsing static 2D web pages."
            ),
            icon = Icons.Rounded.Animation,
            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.primary
        ),
        actionLabel = if (!appleDuoEnabled) "Enable Apple Duo" else "Got it",
        onActionClick = {
            if (!appleDuoEnabled) onAppleDuoEnabledChange(true)
        }
    )

    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "display_zoom_settings", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.screen_display_title),
                    subtitle = stringResource(R.string.screen_display_subtitle),
                    onBack = onNavigateBack
                )
            }
        ) { topInset ->

            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize()
                    .scrollMotionBlur(scrollState)
                    .verticalScroll(scrollState, flingBehavior = com.velunara.browser.ui.theme.layout.velunaraFlingBehavior())
                    .padding(start = 16.dp, end = 16.dp, top = topInset + 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Accessibility & Display Options Card
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_accessibility_display_options),
                    iconRes = com.velunara.browser.R.drawable.mobile_vibrate_filled,
                    cardId = "display",
                    highlightIds = listOf(
                        "display_haptics",
                        "display_predictive_back",
                        "display_depth_blur",
                        "display_font_scale",
                        "display_zoom_level",
                    ),
                    targetHighlightId = targetHighlightItemId
                ) {
                    val hapticsEnabled = touchHaptics || scrollHaptics
                    // The style slider row sits right under the switch, and only while it is on.
                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = if (predictiveBack) 5 else 4) { rowIndex, position ->
                        if (predictiveBack && rowIndex == 2) {
                            VelunaraBackStyleSettingsRow(
                                position = position,
                                style = predictiveBackStyle,
                                exitDirection = predictiveBackExitDirection,
                                depthBlur = depthBlur,
                                onStyleChange = onPredictiveBackStyleChange,
                                onExitDirectionChange = onPredictiveBackExitDirectionChange,
                            )
                            return@VelunaraGroup
                        }
                        val index = if (predictiveBack && rowIndex > 2) rowIndex - 1 else rowIndex
                        when (index) {
                            0 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_immersive_fullscreen),
                                    subtitle = stringResource(R.string.ui_immersive_fullscreen_summary),
                                    icon = Icons.Rounded.Fullscreen,
                                    checked = immersiveFullScreen,
                                    position = position,
                                    onCheckedChange = onImmersiveFullScreenChange
                                )
                            }
                            1 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_predictive_back_animations),
                                    subtitle = stringResource(R.string.ui_enable_fluid_predictive_back_gesture),
                                    icon = Icons.Rounded.Animation,
                                    checked = predictiveBack,
                                    position = position,
                                    onCheckedChange = onPredictiveBackChange
                                )
                            }
                            2 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_depth_blur_effects),
                                    subtitle = if (predictiveBack) {
                                        stringResource(R.string.ui_show_24_dp_depth_blur)
                                    } else {
                                        "Requires Predictive Back Animations above."
                                    },
                                    icon = Icons.Rounded.BlurOn,
                                    checked = depthBlur,
                                    position = position,
                                    onCheckedChange = onDepthBlurChange,
                                    modifier = Modifier.graphicsLayer { alpha = if (predictiveBack) 1f else 0.55f }
                                )
                            }
                            3 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = "Haptics",
                                    subtitle = "Tactile feedback for button presses, gestures, and scrolling",
                                    icon = Icons.Rounded.Vibration,
                                    checked = hapticsEnabled,
                                    position = position,
                                    onCheckedChange = { newValue ->
                                        if (onHapticsChange != null) {
                                            onHapticsChange(newValue)
                                        } else {
                                            onTouchHapticsChange(newValue)
                                            onScrollHapticsChange(newValue)
                                        }
                                        if (newValue) {
                                            com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).selectionChanged(context)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Text Font Scale Slider & Live Box
                    com.velunara.browser.ui.containment.VelunaraHeroCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.ui_text_font_scale),
                                    style = VelunaraText.rowTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${(fontSizeScale * 100f).toInt()}%",
                                    style = VelunaraText.value,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            VelunaraSlider(
                                value = fontSizeScale,
                                onValueChange = onFontSizeScaleChange,
                                valueRange = 0.7f..1.5f,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        stringResource(R.string.ui_live_font_preview, (fontSizeScale * 100).toInt()),
                                        style = VelunaraText.badge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "The quick brown fox jumps over the lazy dog.",
                                        fontSize = (15 * fontSizeScale).sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Default Page Zoom Slider & Live Box
                    com.velunara.browser.ui.containment.VelunaraHeroCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(R.string.ui_default_page_zoom),
                                    style = VelunaraText.rowTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "${(zoomLevelScale * 100f).toInt()}%",
                                    style = VelunaraText.value,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            VelunaraSlider(
                                value = zoomLevelScale,
                                onValueChange = onZoomLevelScaleChange,
                                valueRange = 0.8f..2.0f,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        stringResource(R.string.ui_live_zoom_preview, (zoomLevelScale * 100).toInt()),
                                        style = VelunaraText.badge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((75 * zoomLevelScale).dp)
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(shape = ExpressiveButtonShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size((12 * zoomLevelScale).dp)) {}
                                                Text(
                                                    stringResource(R.string.ui_sample_web_page_article),
                                                    fontSize = (12 * zoomLevelScale).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                stringResource(R.string.ui_rendering_responsive_web_content_at, (zoomLevelScale * 100).toInt()),
                                                fontSize = (10 * zoomLevelScale).sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_force_enable_zoom_override_viewport),
                                    subtitle = stringResource(R.string.ui_override_website_viewport_locks_user),
                                    icon = Icons.Rounded.ZoomIn,
                                    checked = forceZoom,
                                    position = position,
                                    onCheckedChange = onForceZoomChange
                                )
                            }
                            1 -> {
                                com.velunara.browser.ui.containment.VelunaraGroupRow(
                                    icon = Icons.Rounded.ClosedCaption,
                                    title = stringResource(R.string.ui_system_captions_preferences),
                                    subtitle = stringResource(R.string.ui_configure_system_level_closed_captioni),
                                    position = position,
                                    onClick = { VelunaraAccessibilityEngine.launchCaptionSettings(context) },
                                    trailing = {
                                        Icon(
                                            imageVector = Icons.Rounded.OpenInNew,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                // Experimental & Advanced Section (collapsed by default; auto-expands on search match)
                VelunaraSettingsSection(
                    title = "Experimental & Advanced",
                    icon = Icons.Rounded.Science,
                    cardId = "display_experimental",
                    highlightIds = experimentalHighlightIds,
                    targetHighlightId = targetHighlightItemId,
                    collapsible = true,
                    expanded = experimentalExpanded,
                    onToggleExpand = { experimentalExpanded = !experimentalExpanded },
                    onInfoClick = { showAppleDuoExplainer = true }
                ) {
                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 6) { index, position ->
                        when (index) {
                            0 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_touchpad_two_finger_navigation),
                                    subtitle = stringResource(R.string.ui_swipe_horizontally_with_two_fingers),
                                    icon = Icons.Rounded.Swipe,
                                    checked = touchpadSwipeNav,
                                    position = position,
                                    onCheckedChange = onTouchpadSwipeNavChange
                                )
                            }
                            1 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_simplified_view_for_webpages),
                                    subtitle = stringResource(R.string.ui_detect_article_content_and_enable),
                                    icon = Icons.Rounded.Article,
                                    checked = readerModeDetection,
                                    position = position,
                                    onCheckedChange = onReaderModeDetectionChange
                                )
                            }
                            2 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_double_back_to_exit),
                                    subtitle = stringResource(R.string.ui_press_back_twice_quickly_to),
                                    icon = Icons.Rounded.ExitToApp,
                                    checked = doubleBackExit,
                                    position = position,
                                    onCheckedChange = onDoubleBackExitChange
                                )
                            }
                            3 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_caret_browsing_f7_shortcut),
                                    subtitle = stringResource(R.string.ui_navigate_and_select_text_within),
                                    icon = Icons.Rounded.TextFormat,
                                    checked = caretBrowsing,
                                    position = position,
                                    onCheckedChange = { newValue ->
                                        onCaretBrowsingChange(newValue)
                                        val act = context as? com.velunara.browser.activity.MainActivity
                                        VelunaraAccessibilityEngine.setCaretBrowsing(context, act?.currentAlbumController, newValue)
                                    }
                                )
                            }
                            4 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = "Open redirects in background",
                                    subtitle = "Open external redirect links in the background without stealing active tab focus",
                                    icon = Icons.Rounded.OpenInNew,
                                    checked = openRedirectsInBackground,
                                    position = position,
                                    onCheckedChange = onOpenRedirectsInBackgroundChange
                                )
                            }
                            5 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    position = position,
                                    title = stringResource(R.string.menu_beta_setting_title),
                                    subtitle = stringResource(R.string.menu_beta_setting_subtitle),
                                    icon = Icons.Rounded.Science,
                                    checked = newMainMenuBeta,
                                    onCheckedChange = onNewMainMenuBetaChange,
                                    titleSuffix = {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        ) {
                                            Text(
                                                text = stringResource(R.string.menu_beta_badge),
                                                style = VelunaraText.badge,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Apple Duo (BETA) moved into Experimental & Advanced
                    Text(
                        text = stringResource(R.string.ui_real_time_frosted_glass_fold),
                        style = VelunaraText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                        title = stringResource(R.string.ui_enable_apple_duo_fold_effect),
                        subtitle = stringResource(R.string.ui_apply_dynamic_frosted_glass_fold),
                        icon = Icons.Rounded.Animation,
                        checked = appleDuoEnabled,
                        onCheckedChange = onAppleDuoEnabledChange
                    )

                    if (appleDuoEnabled) {
                        com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                            title = stringResource(R.string.ui_show_in_websites),
                            subtitle = stringResource(R.string.ui_keep_the_3d_frosted_fold),
                            icon = Icons.Rounded.Language,
                            checked = appleDuoWebsites,
                            onCheckedChange = onAppleDuoWebsitesChange
                        )

                        com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                            title = if (appleDuoUseSensor && appleDuoHasSensor) "Sensor Motion Tracking" else "Manual Tilt Control",
                            subtitle = if (!appleDuoHasSensor) "Rotation sensor unavailable on this device — manual mode active" else "Use gyroscope and game rotation sensors for 6DoF tilt",
                            icon = if (appleDuoUseSensor && appleDuoHasSensor) Icons.Rounded.ScreenRotation else Icons.Rounded.Tune,
                            checked = appleDuoUseSensor && appleDuoHasSensor,
                            enabled = appleDuoHasSensor,
                            onCheckedChange = onAppleDuoUseSensorChange
                        )

                        if (!appleDuoUseSensor || !appleDuoHasSensor) {
                            com.velunara.browser.ui.containment.VelunaraHeroCard {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ui_manual_tilt_angle),
                                            style = VelunaraText.sectionHeader,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_1f_hinge_s).format(appleDuoManualTilt, if (appleDuoManualTilt >= 0f) "Right" else "Left"),
                                            style = VelunaraText.value,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    VelunaraSlider(
                                        value = appleDuoManualTilt,
                                        onValueChange = onAppleDuoManualTiltChange,
                                        valueRange = -45f..45f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = stringResource(R.string.ui_auto_recenter_washout),
                                subtitle = stringResource(R.string.ui_live_tilt_1f_hinge_s).format(appleDuoCurrentTilt, if (appleDuoCurrentHinge >= 0f) "Right" else "Left"),
                                icon = Icons.Rounded.Autorenew,
                                checked = appleDuoAutoRecenter,
                                onCheckedChange = onAppleDuoAutoRecenterChange
                            )

                            com.velunara.browser.ui.containment.VelunaraHeroCard {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Button(
                                        onClick = onAppleDuoRecalibrate,
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.FilterCenterFocus, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.ui_recalibrate_zero_pose))
                                    }
                                }
                            }
                        }

                        com.velunara.browser.ui.containment.VelunaraHeroCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.ui_physics_shader_tuning),
                                    style = VelunaraText.sectionHeader,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                // Eye Distance Slider
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ui_eye_distance),
                                            style = VelunaraText.sectionHeader,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_0f_mm).format(appleDuoEyeDistance),
                                            style = VelunaraText.value,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    VelunaraSlider(
                                        value = appleDuoEyeDistance,
                                        onValueChange = onAppleDuoEyeDistanceChange,
                                        valueRange = 200f..800f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Blur Spread Slider
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ui_blur_spread_radius),
                                            style = VelunaraText.sectionHeader,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "%.3f".format(appleDuoBlurSpread),
                                            style = VelunaraText.value,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    VelunaraSlider(
                                        value = appleDuoBlurSpread,
                                        onValueChange = onAppleDuoBlurSpreadChange,
                                        valueRange = 0.02f..0.30f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                // Darkening Slider
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ui_glass_frost_darkening),
                                            style = VelunaraText.sectionHeader,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "%.3f".format(appleDuoDarkening),
                                            style = VelunaraText.value,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    VelunaraSlider(
                                        value = appleDuoDarkening,
                                        onValueChange = onAppleDuoDarkeningChange,
                                        valueRange = 0.001f..0.05f,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}
