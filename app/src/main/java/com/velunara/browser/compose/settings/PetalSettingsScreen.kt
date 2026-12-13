/*
 * VelunaraSettingsScreen.kt
 * Main Material 3 Settings Screen for Velunara Browser.
 * Fully migrated to Hilt ViewModel architecture & RvSystem-Monitor visual style.
 */

package com.velunara.browser.compose.settings

import androidx.lifecycle.compose.collectAsStateWithLifecycle

import android.content.SharedPreferences
import androidx.annotation.StringRes
import com.velunara.browser.R
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import kotlinx.coroutines.launch
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.compose.settings.screens.*
import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.motion.MotionGate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.saveable.rememberSaveable
import com.velunara.browser.predictive.LocalZenithHeaderActive
import com.velunara.browser.predictive.LocalZenithHeaderHoisted
import com.velunara.browser.predictive.VelunaraPredictiveJunction
import com.velunara.browser.predictive.VelunaraContentSnapshot
import com.velunara.browser.predictive.VelunaraPredictiveBackSurface
import com.velunara.browser.predictive.VelunaraScreenWrapper
import com.velunara.browser.predictive.VelunaraSubPageHost
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.HeaderActionIcon
import com.velunara.browser.ui.theme.*

enum class SettingsCategory(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val iconRes: Int
) {
    OVERVIEW(R.string.settings_cat_overview, R.string.settings_cat_overview_desc, com.velunara.browser.R.drawable.settings_filled),
    API_INTEGRATIONS(R.string.settings_cat_api, R.string.settings_cat_api_desc, com.velunara.browser.R.drawable.ic_ai_stars),
    APPEARANCE(R.string.settings_cat_appearance, R.string.settings_cat_appearance_desc, com.velunara.browser.R.drawable.brightness_medium_filled),
    APP_ICON(R.string.settings_cat_app_icon, R.string.settings_cat_app_icon_desc, com.velunara.browser.R.drawable.ic_velunara_filled),
    PRIVACY(R.string.settings_cat_privacy, R.string.settings_cat_privacy_desc, com.velunara.browser.R.drawable.layers_filled),
    APP_LOCK(R.string.settings_cat_app_lock, R.string.settings_cat_app_lock_desc, com.velunara.browser.R.drawable.lock_filled),
    SEARCH_HOMEPAGE(R.string.settings_cat_search_home, R.string.settings_cat_search_home_desc, com.velunara.browser.R.drawable.home_filled),
    DISPLAY_ZOOM(R.string.settings_cat_accessibility, R.string.settings_cat_accessibility_desc, com.velunara.browser.R.drawable.mobile_vibrate_filled),
    ADDRESS_BAR(R.string.settings_cat_address_bar, R.string.settings_cat_address_bar_desc, com.velunara.browser.R.drawable.ic_search),
    MEDIA(R.string.settings_cat_media, R.string.settings_cat_media_desc, com.velunara.browser.R.drawable.video_filled),
    DOWNLOADS(R.string.settings_cat_downloads, R.string.settings_cat_downloads_desc, com.velunara.browser.R.drawable.icon_download),
    TABS(R.string.settings_cat_tabs, R.string.settings_cat_tabs_desc, com.velunara.browser.R.drawable.icon_tab),
    ACCOUNT_SYNC(R.string.settings_cat_account_sync, R.string.settings_cat_account_sync_desc, com.velunara.browser.R.drawable.layers_filled),
    EXTENSIONS(R.string.settings_cat_extensions, R.string.settings_cat_extensions_desc, com.velunara.browser.R.drawable.app_registration),
    MISCELLANEOUS(R.string.settings_cat_misc, R.string.settings_cat_misc_desc, com.velunara.browser.R.drawable.app_registration),
    DATA_STORAGE(R.string.settings_cat_data_backup, R.string.settings_cat_data_backup_desc, com.velunara.browser.R.drawable.backup_filled),
    UPDATER(R.string.settings_cat_updates, R.string.settings_cat_updates_desc, com.velunara.browser.R.drawable.update_rounded),
    ABOUT(R.string.settings_cat_about, R.string.settings_cat_about_desc, com.velunara.browser.R.drawable.info_filled)
}

/**
 * Velunara's semantic icon accent mapping per Settings category:
 * - Primary: Core navigation and browsing infrastructure.
 * - Secondary: Supporting tools, media, extensions and downloads.
 * - Tertiary: Expressive customization, privacy shields, AI and security.
 * - Neutral: General info, updater and diagnostics.
 */
fun SettingsCategory.iconAccent(): com.velunara.browser.ui.theme.VelunaraIconAccent = when (this) {
    SettingsCategory.OVERVIEW,
    SettingsCategory.SEARCH_HOMEPAGE,
    SettingsCategory.ADDRESS_BAR,
    SettingsCategory.TABS,
    SettingsCategory.ACCOUNT_SYNC -> com.velunara.browser.ui.theme.VelunaraIconAccent.PRIMARY

    SettingsCategory.DOWNLOADS,
    SettingsCategory.MEDIA,
    SettingsCategory.EXTENSIONS,
    SettingsCategory.DATA_STORAGE -> com.velunara.browser.ui.theme.VelunaraIconAccent.SECONDARY

    SettingsCategory.API_INTEGRATIONS,
    SettingsCategory.APPEARANCE,
    SettingsCategory.APP_ICON,
    SettingsCategory.PRIVACY,
    SettingsCategory.APP_LOCK,
    SettingsCategory.DISPLAY_ZOOM -> com.velunara.browser.ui.theme.VelunaraIconAccent.TERTIARY

    SettingsCategory.UPDATER,
    SettingsCategory.ABOUT,
    SettingsCategory.MISCELLANEOUS -> com.velunara.browser.ui.theme.VelunaraIconAccent.NEUTRAL
}

private val HUB_ICON_ACCENTS = arrayOf(
    com.velunara.browser.ui.theme.VelunaraIconAccent.PRIMARY,
    com.velunara.browser.ui.theme.VelunaraIconAccent.SECONDARY,
    com.velunara.browser.ui.theme.VelunaraIconAccent.TERTIARY,
    com.velunara.browser.ui.theme.VelunaraIconAccent.NEUTRAL
)

private val HUB_SETTINGS_CATEGORIES: List<SettingsCategory> by lazy {
    SettingsCategory.entries.filter { it != SettingsCategory.OVERVIEW }
}

/**
 * Fixed-position icon accent for the Settings Hub "Categories" list so adjacent rows never
 * repeat the same color and each category keeps its color while filtering/searching.
 */
fun SettingsCategory.hubIconAccent(): com.velunara.browser.ui.theme.VelunaraIconAccent {
    val idx = HUB_SETTINGS_CATEGORIES.indexOf(this)
    if (idx < 0) return com.velunara.browser.ui.theme.VelunaraIconAccent.PRIMARY
    return HUB_ICON_ACCENTS[idx % HUB_ICON_ACCENTS.size]
}

object VelunaraSettingsBridge {
    @JvmStatic
    @JvmOverloads
    fun createSettingsView(activity: ComponentActivity, initialCategory: SettingsCategory = SettingsCategory.OVERVIEW, onBackPress: () -> Unit): ComposeView {
        val rootView = activity.findViewById<android.view.View>(android.R.id.content) ?: activity.window.decorView
        VelunaraContentSnapshot.capture(rootView)
        return ComposeView(activity).apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeViewModelStoreOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val snapshotBitmap = remember { VelunaraContentSnapshot.current?.asImageBitmap() }
                DisposableEffect(Unit) {
                    onDispose {
                        VelunaraContentSnapshot.clear()
                    }
                }
                val context = LocalContext.current
                val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }

                var styleName by remember { mutableStateOf(sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT") }
                var paletteId by remember { mutableStateOf(sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId) }
                var dynamicColor by remember { mutableStateOf(sp.getBoolean("useDynamicColor", isDynamicColorSupported)) }
                var isAmoled by remember { mutableStateOf(sp.getBoolean("sp_amoled", false)) }
                var isExpressiveColors by remember { mutableStateOf(sp.getBoolean("sp_expressive_colors", false)) }
                var themeConfigName by remember { mutableStateOf(sp.getString("sp_theme_config", "FOLLOW_SYSTEM") ?: "FOLLOW_SYSTEM") }

                DisposableEffect(sp) {
                    val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        when (key) {
                            "sp_color_style" -> styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                            "sp_palette_id" -> paletteId = sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
                            "useDynamicColor" -> dynamicColor = sp.getBoolean("useDynamicColor", isDynamicColorSupported)
                            "sp_amoled" -> isAmoled = sp.getBoolean("sp_amoled", false)
                            "sp_theme_config" -> themeConfigName = sp.getString("sp_theme_config", "FOLLOW_SYSTEM") ?: "FOLLOW_SYSTEM"
                            "sp_expressive_colors" -> isExpressiveColors = sp.getBoolean("sp_expressive_colors", false)
                        }
                    }
                    sp.registerOnSharedPreferenceChangeListener(listener)
                    onDispose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
                }

                val fontState = rememberFontState()
                val colorStyle = remember(styleName) {
                    try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }
                }
                val themeConfig = remember(themeConfigName) {
                    try { ThemeConfig.valueOf(themeConfigName) } catch (e: Exception) { ThemeConfig.FOLLOW_SYSTEM }
                }

                val systemDark = isSystemInDarkTheme()
                val isDarkTheme = when (themeConfig) {
                    ThemeConfig.FOLLOW_SYSTEM -> systemDark
                    ThemeConfig.LIGHT -> false
                    ThemeConfig.DARK -> true
                }

                VelunaraExpressiveTheme(
                    darkTheme = isDarkTheme,
                    dynamicColor = dynamicColor,
                    useAmoled = isAmoled,
                    expressiveColors = isExpressiveColors,
                    fontState = fontState,
                    colorStyle = colorStyle,
                    paletteId = paletteId
                ) {
                    VelunaraSettingsScreen(
                        backgroundSnapshot = snapshotBitmap,
                        initialCategory = initialCategory,
                        onBackPress = onBackPress
                    )
                }
            }
        }
    }
}

private val SettingsPushEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private const val SETTINGS_PUSH_MS = 340
private const val SETTINGS_POP_MS = 300

/**
 * One persistent composition for the hub and every category page.
 *
 * The old version swapped between two completely different trees (hub-only vs hub+page) whenever a
 * category opened or closed. That tore down and rebuilt the hub and the predictive-back handler at
 * the exact moment the gesture committed (the visible pop at the end of the back animation), and
 * the open animation was a container transform that shrank a whole blank page down to the tapped
 * row. Now the hub stays composed underneath at all times, a category is a layer pushed on top of
 * it (shared-axis slide + fade, hub parallax/dim/blur easing in alongside), and back, gesture or
 * arrow, simply pops that layer.
 */
@Composable
fun VelunaraSettingsScreen(
    backgroundSnapshot: ImageBitmap? = null,
    initialCategory: SettingsCategory = SettingsCategory.OVERVIEW,
    onBackPress: () -> Unit = {}
) {
    var pageCategory by remember(initialCategory) {
        mutableStateOf<SettingsCategory?>(initialCategory.takeIf { it != SettingsCategory.OVERVIEW })
    }
    var activeHeaderCategory by remember(initialCategory) {
        mutableStateOf<SettingsCategory?>(initialCategory.takeIf { it != SettingsCategory.OVERVIEW })
    }
    var currentHighlightId by remember { mutableStateOf<String?>(null) }
    // Set when a category is opened from inside another one (App Icon from Appearance, App Lock from
    // Privacy, ...): back then returns to that page with the content crossfade instead of leaving.
    var parentCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    // 0 = hub only, 1 = category page fully pushed. Starts pushed when we were opened straight into a category.
    val push = remember(initialCategory) {
        Animatable(if (initialCategory != SettingsCategory.OVERVIEW) 1f else 0f)
    }
    // Keep category wallpaper isolated and pre-warmed for category pages
    val categoryWallpaper = com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper()
    val drilled = pageCategory != null || push.value > 0.001f
    val behindFraction: () -> Float = remember(push) { { push.value } }

    val junctionPredictiveEnabled by VelunaraPredictiveJunction.isPredictiveBackEnabled.collectAsStateWithLifecycle()
    val isZenithMode = remember(junctionPredictiveEnabled, pageCategory) {
        VelunaraPredictiveJunction.shouldUseZenithHeaderTransition(
            isPredictiveSettingEnabled = junctionPredictiveEnabled,
            pageKey = if (pageCategory != null) "CATEGORY_DRILLDOWN" else null
        )
    }

    fun openCategory(category: SettingsCategory, highlightId: String?) {
        searchQuery = ""
        currentHighlightId = highlightId
        val wasOpen = pageCategory != null
        parentCategory = if (wasOpen && pageCategory != category) pageCategory else null
        activeHeaderCategory = category
        pageCategory = category
        if (!wasOpen) {
            scope.launch {
                push.snapTo(0f)
                // (1) Pre-warm category wallpaper: gate start of push animation until ready and recorded (or ~100ms timeout)
                val start = android.os.SystemClock.uptimeMillis()
                while (android.os.SystemClock.uptimeMillis() - start < 100L) {
                    if (categoryWallpaper.ready && categoryWallpaper.hasRecorded) break
                    kotlinx.coroutines.delay(16)
                }
                MotionGate.withMotionSuspend("settings_category_push") {
                    push.animateTo(1f, VelunaraSpring.calm())
                }
            }
        }
    }

    // Arrow / in-page back: animate the page out, then drop it.
    fun popToParent(): Boolean {
        val parent = parentCategory ?: return false
        parentCategory = null
        currentHighlightId = null
        activeHeaderCategory = parent
        pageCategory = parent
        return true
    }

    fun closeCategory() {
        if (popToParent()) return
        activeHeaderCategory = null
        scope.launch {
            MotionGate.withMotionSuspend("settings_category_pop") {
                push.animateTo(0f, VelunaraSpring.calm())
            }
            pageCategory = null
            parentCategory = null
            currentHighlightId = null
            categoryWallpaper.ready = false
            categoryWallpaper.hasRecorded = false
        }
    }

    val hasSearchOverlay = isSearchOpen || searchQuery.isNotEmpty()
    if (hasSearchOverlay) {
        androidx.activity.compose.BackHandler(enabled = true) {
            isSearchOpen = false
            searchQuery = ""
        }
    }

    // Nested categories delegate back handling to Layer 2's VelunaraSubPageHost; the outer surface
    // stays disabled while a nested sub-page is open so the inner surface wins cleanly.
    VelunaraPredictiveBackSurface(
        enabled = !hasSearchOverlay && parentCategory == null,
        // Popping a category keeps Settings on screen, so only park the pose when leaving Settings,
        // and only let the root animate its live page behind when Settings itself is dismissed.
        holdDismissedPose = pageCategory == null,
        useLiveUnderlay = pageCategory == null,
        onBack = {
            if (pageCategory != null) {
                // The gesture already slid the page away; remove it without a second animation.
                activeHeaderCategory = null
                pageCategory = null
                parentCategory = null
                currentHighlightId = null
                categoryWallpaper.ready = false
                categoryWallpaper.hasRecorded = false
                // Run the snap immediately (not on the next dispatch) so the hub never re-applies its
                // depth pose for a frame after the swipe finished.
                scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { push.snapTo(0f) }
            } else {
                onBackPress()
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            CompositionLocalProvider(
                LocalZenithHeaderHoisted provides false,
                LocalZenithHeaderActive provides isZenithMode
            ) {
                // Layer 1: Root Settings Hub Screen. Completely wrapped inside VelunaraScreenWrapper (Header + List).
                VelunaraScreenWrapper(
                    isBehind = drilled,
                    backgroundSnapshot = if (drilled) null else backgroundSnapshot,
                    behindFraction = if (drilled) behindFraction else null,
                    modifier = Modifier.fillMaxSize()
                ) {
                    SettingsHubScreen(
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onCategoryClick = { category, highlightId -> openCategory(category, highlightId) },
                        onNavigateBack = { if (hasSearchOverlay) { isSearchOpen = false; searchQuery = "" } else onBackPress() },
                        isSearchOpen = isSearchOpen,
                        onSearchOpenChange = { isSearchOpen = it }
                    )
                }

                // Layer 2: Category Drill-Down Screen. Completely wrapped inside VelunaraScreenWrapper (Header + Content).
                val shown = pageCategory
                if (shown != null) {
                    VelunaraScreenWrapper(
                        isBehind = false,
                        customGlassWallpaper = categoryWallpaper,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val e = push.value
                                val scale = 0.94f + 0.06f * e
                                scaleX = scale
                                scaleY = scale
                                translationX = (1f - e) * size.width * 0.25f
                                // Item 1 & 2: Pre-warm gate & smooth 1.4f alpha ramp to eliminate hard cut
                                val isPrewarmed = categoryWallpaper.ready && categoryWallpaper.hasRecorded
                                val baseAlpha = if (isPrewarmed || e > 0.01f) (e * 1.4f).coerceIn(0f, 1f) else 0f
                                alpha = baseAlpha
                            }
                    ) {
                        val baseCategory = parentCategory ?: shown
                        VelunaraSubPageHost(
                            visible = parentCategory != null,
                            onBack = { popToParent() },
                            parent = {
                                CompositionLocalProvider(com.velunara.browser.predictive.LocalBlockSubPageBack provides (parentCategory != null)) {
                                    RenderCategoryContent(
                                        category = baseCategory,
                                        targetHighlightItemId = if (parentCategory == null) currentHighlightId else null,
                                        onNavigateToAddressBar = { openCategory(SettingsCategory.ADDRESS_BAR, null) },
                                        onNavigateToDownloads = { openCategory(SettingsCategory.DOWNLOADS, null) },
                                        onNavigateToUpdater = { openCategory(SettingsCategory.UPDATER, null) },
                                        onNavigateToAppIcon = { openCategory(SettingsCategory.APP_ICON, null) },
                                        onNavigateToAppLock = { openCategory(SettingsCategory.APP_LOCK, null) },
                                        onNavigateBack = { closeCategory() }
                                    )
                                }
                            },
                            subPage = {
                                if (parentCategory != null) {
                                    RenderCategoryContent(
                                        category = shown,
                                        targetHighlightItemId = currentHighlightId,
                                        onNavigateToAddressBar = { openCategory(SettingsCategory.ADDRESS_BAR, null) },
                                        onNavigateToDownloads = { openCategory(SettingsCategory.DOWNLOADS, null) },
                                        onNavigateToUpdater = { openCategory(SettingsCategory.UPDATER, null) },
                                        onNavigateToAppIcon = { openCategory(SettingsCategory.APP_ICON, null) },
                                        onNavigateToAppLock = { openCategory(SettingsCategory.APP_LOCK, null) },
                                        onNavigateBack = { closeCategory() }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderCategoryContent(
    category: SettingsCategory,
    targetHighlightItemId: String? = null,
    onNavigateToAddressBar: () -> Unit = {},
    onNavigateToDownloads: () -> Unit = {},
    onNavigateToUpdater: () -> Unit = {},
    onNavigateToAppIcon: () -> Unit = {},
    onNavigateToAppLock: () -> Unit = {},
    onNavigateBack: () -> Unit
) {
    CompositionLocalProvider(com.velunara.browser.ui.theme.LocalVelunaraIconAccent provides category.iconAccent()) {
        when (category) {
        SettingsCategory.OVERVIEW -> {}
        SettingsCategory.API_INTEGRATIONS -> {
            ApiIntegrationsSettingsScreen(onNavigateBack = onNavigateBack, targetHighlightItemId = targetHighlightItemId)
        }
        SettingsCategory.APPEARANCE -> {
            AppearanceSettingsScreen(onNavigateBack = onNavigateBack, targetHighlightItemId = targetHighlightItemId, onNavigateToAppIcon = onNavigateToAppIcon)
        }
        SettingsCategory.APP_ICON -> {
            AppIconSettingsScreen(onNavigateBack = onNavigateBack, targetHighlightItemId = targetHighlightItemId)
        }
        SettingsCategory.PRIVACY -> {
            PrivacySettingsScreen(onNavigateBack = onNavigateBack, targetHighlightItemId = targetHighlightItemId, onNavigateToAppLock = onNavigateToAppLock)
        }
        SettingsCategory.APP_LOCK -> {
            // Rendered inline: the Settings container already owns the single predictive-back surface.
            com.velunara.browser.compose.security.VelunaraAppLockConfigScreen(
                onBack = onNavigateBack,
                wrapPredictive = false
            )
        }
        SettingsCategory.SEARCH_HOMEPAGE -> {
            SearchHomeSettingsScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToAddressBarSettings = onNavigateToAddressBar,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.DISPLAY_ZOOM -> {
            DisplaySettingsScreen(
                onNavigateBack = onNavigateBack,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.ADDRESS_BAR -> {
            AddressBarSettingsScreen(onNavigateBack = onNavigateBack, targetHighlightItemId = targetHighlightItemId)
        }
        SettingsCategory.MEDIA -> {
            MediaSettingsScreen(
                onNavigateBack = onNavigateBack,
                onNavigateToDownloads = onNavigateToDownloads,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.DOWNLOADS -> {
            DownloadSettingsScreen(onNavigateBack = onNavigateBack, targetHighlightItemId = targetHighlightItemId)
        }
        SettingsCategory.TABS -> {
            TabsSettingsScreen(
                onNavigateBack = onNavigateBack,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.ACCOUNT_SYNC -> {
            com.velunara.browser.account.VelunaraAccountScreen(
                onBack = onNavigateBack,
                wrapPredictive = false
            )
        }
        SettingsCategory.EXTENSIONS -> {
            com.velunara.browser.compose.extensions.VelunaraExtensionsScreen(
                onDismiss = onNavigateBack,
                wrapPredictive = false
            )
        }
        SettingsCategory.MISCELLANEOUS -> {
            MiscSettingsScreen(
                onNavigateBack = onNavigateBack,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.DATA_STORAGE -> {
            DataBackupSettingsScreen(
                onNavigateBack = onNavigateBack,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.UPDATER -> {
            UpdaterSettingsScreen(
                onNavigateBack = onNavigateBack,
                targetHighlightItemId = targetHighlightItemId
            )
        }
        SettingsCategory.ABOUT -> {
            AboutSettingsScreen(
                onNavigateBack = onNavigateBack,
                targetHighlightItemId = targetHighlightItemId,
                onNavigateToUpdater = onNavigateToUpdater
            )
        }
    }
    }
}
