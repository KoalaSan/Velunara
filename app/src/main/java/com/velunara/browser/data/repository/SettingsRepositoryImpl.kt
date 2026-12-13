package com.velunara.browser.data.repository

import com.velunara.browser.download.DownloadPrefs
import android.app.Application
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.velunara.browser.predictive.VelunaraPredictiveJunction
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.CustomFontSettings
import com.velunara.browser.ui.theme.FontAccentMode
import com.velunara.browser.ui.theme.FontAxes
import com.velunara.browser.ui.theme.FontState
import com.velunara.browser.ui.theme.FontTier
import com.velunara.browser.ui.theme.GSFlexPreset
import com.velunara.browser.ui.theme.VelunaraFontPrefs
import com.velunara.browser.ui.theme.ThemeConfig
import com.velunara.browser.ui.theme.defaultPaletteId
import com.velunara.browser.ui.theme.isDynamicColorSupported
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val application: Application
) : SettingsRepository {

    private val sp: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(application)

    // Held strongly: SharedPreferences only keeps weak references to its listeners.
    private val glancePrefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == null || key.startsWith("sp_liquid_glass") || key == "useDynamicColor" || key == "sp_palette_id" || key == "sp_color_style" || key == "sp_amoled" || key == "sp_theme_config" || VelunaraFontPrefs.isFontKey(key)) {
            com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
        }
    }

    init {
        sp.registerOnSharedPreferenceChangeListener(glancePrefsListener)
    }

    private fun <T> preferenceFlow(key: String, getter: () -> T): Flow<T> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey == null || changedKey == key) {
                trySend(getter())
            }
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }.onStart { emit(getter()) }.distinctUntilChanged()

    private fun <T> preferenceFlow(keys: Set<String>, getter: () -> T): Flow<T> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changedKey ->
            if (changedKey == null || keys.contains(changedKey)) {
                trySend(getter())
            }
        }
        sp.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }.onStart { emit(getter()) }.distinctUntilChanged()

    // Appearance & Theming
    override val fontState: Flow<FontState> = preferenceFlow(VelunaraFontPrefs.ALL_FONT_KEYS) {
        VelunaraFontPrefs.load(sp, application)
    }

    override val appFont: Flow<AppFont> = preferenceFlow(VelunaraFontPrefs.KEY_APP_FONT) {
        AppFont.fromName(sp.getString(VelunaraFontPrefs.KEY_APP_FONT, AppFont.VELUNARA.name))
    }

    override val gsFlexPreset: Flow<GSFlexPreset> = preferenceFlow(VelunaraFontPrefs.KEY_GS_PRESET) {
        GSFlexPreset.fromName(sp.getString(VelunaraFontPrefs.KEY_GS_PRESET, GSFlexPreset.VELUNARA_SIGNATURE.name))
    }

    override val gsFlexSettings: Flow<com.velunara.browser.ui.theme.GSFlexSettings> = preferenceFlow(
        VelunaraFontPrefs.ALL_FONT_KEYS
    ) {
        VelunaraFontPrefs.loadGSFlexSettings(sp)
    }

    override val nunitoWeight: Flow<Int> = preferenceFlow(VelunaraFontPrefs.KEY_NUNITO_WEIGHT) {
        VelunaraFontPrefs.load(sp, application).nunitoWeight
    }

    override val customFontSettings: Flow<CustomFontSettings> = preferenceFlow(VelunaraFontPrefs.ALL_FONT_KEYS) {
        VelunaraFontPrefs.loadCustomFontSettings(sp)
    }

    override val fontAccentMode: Flow<FontAccentMode> = preferenceFlow(VelunaraFontPrefs.KEY_FONT_ACCENT) {
        FontAccentMode.fromName(sp.getString(VelunaraFontPrefs.KEY_FONT_ACCENT, FontAccentMode.OFF.name))
    }

    override val readerFollowsAppFont: Flow<Boolean> = preferenceFlow(VelunaraFontPrefs.KEY_READER_FOLLOWS_APP_FONT) {
        sp.getBoolean(VelunaraFontPrefs.KEY_READER_FOLLOWS_APP_FONT, false)
    }

    override val colorStyle: Flow<ColorStyle> = preferenceFlow("sp_color_style") {
        try {
            ColorStyle.valueOf(sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT")
        } catch (e: Exception) {
            ColorStyle.TONAL_SPOT
        }
    }

    override val paletteId: Flow<String> = preferenceFlow("sp_palette_id") {
        sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
    }

    override val dynamicColor: Flow<Boolean> = preferenceFlow("useDynamicColor") {
        sp.getBoolean("useDynamicColor", isDynamicColorSupported)
    }

    override val amoledMode: Flow<Boolean> = preferenceFlow("sp_amoled") {
        sp.getBoolean("sp_amoled", false)
    }

    override val themeConfig: Flow<ThemeConfig> = preferenceFlow("sp_theme_config") {
        try {
            ThemeConfig.valueOf(sp.getString("sp_theme_config", "FOLLOW_SYSTEM") ?: "FOLLOW_SYSTEM")
        } catch (e: Exception) {
            ThemeConfig.FOLLOW_SYSTEM
        }
    }

    override val floatingTabBar: Flow<Boolean> = preferenceFlow("sp_floating_tab_bar") {
        sp.getBoolean("sp_floating_tab_bar", true)
    }

    override val expressiveColors: Flow<Boolean> = preferenceFlow("sp_expressive_colors") {
        sp.getBoolean("sp_expressive_colors", false)
    }

    override val expressiveBgShapes: Flow<Boolean> = preferenceFlow("sp_expressive_bg_shapes") {
        sp.getBoolean("sp_expressive_bg_shapes", true)
    }

    override val expressiveShapes35: Flow<Boolean> = kotlinx.coroutines.flow.flowOf(true)

    override val bgShapeChangeMode: Flow<String> = preferenceFlow("sp_bg_shape_change_mode") {
        sp.getString("sp_bg_shape_change_mode", "ALWAYS") ?: "ALWAYS"
    }

    override val bgShapeRotationMin: Flow<Int> = preferenceFlow("sp_bg_shape_rotation_min") {
        sp.getInt("sp_bg_shape_rotation_min", 5)
    }

    override val highRefreshRate: Flow<Boolean> = preferenceFlow("sp_high_refresh_rate") {
        sp.getBoolean("sp_high_refresh_rate", true)
    }

    override val customFontName: Flow<String> = preferenceFlow("sp_custom_font_name") {
        sp.getString("sp_custom_font_name", "No font file selected") ?: "No font file selected"
    }

    override val launchStyle: Flow<String> = preferenceFlow(com.velunara.browser.compose.splash.VelunaraSplashState.PREF_LAUNCH_STYLE) {
        com.velunara.browser.compose.splash.VelunaraSplashState.resolveLaunchStyle(sp)
    }

    override val launchRippleEnabled: Flow<Boolean> = preferenceFlow("sp_launch_ripple_enabled") {
        sp.getBoolean("sp_launch_ripple_enabled", true)
    }

    override val motionBlurEnabled: Flow<Boolean> = preferenceFlow(setOf("sp_motion_blur_enabled", "motion_blur")) {
        sp.getBoolean("sp_motion_blur_enabled", sp.getBoolean("motion_blur", false))
    }

    override val motionBlurScale: Flow<Float> = preferenceFlow(setOf("sp_motion_blur_scale", "motion_blur_scale")) {
        sp.getFloat("sp_motion_blur_scale", sp.getFloat("motion_blur_scale", 1.0f))
    }

    override val liquidGlassUnlocked: Flow<Boolean> = preferenceFlow("sp_liquid_glass_unlocked") {
        true
    }

    override val liquidGlassEnabled: Flow<Boolean> = preferenceFlow("sp_liquid_glass_enabled") {
        sp.getBoolean("sp_liquid_glass_enabled", false)
    }

    override val liquidGlassAlpha: Flow<Float> = preferenceFlow("sp_liquid_glass_alpha") {
        sp.getFloat("sp_liquid_glass_alpha", 0.70f)
    }

    override val liquidGlassSheen: Flow<Float> = preferenceFlow("sp_liquid_glass_sheen") {
        sp.getFloat("sp_liquid_glass_sheen", 0.60f)
    }

    override val liquidGlassRefraction: Flow<Float> = preferenceFlow("sp_liquid_glass_refraction") {
        sp.getFloat("sp_liquid_glass_refraction", 1.0f)
    }

    override val liquidGlassRefractionWidth: Flow<Float> = preferenceFlow("sp_liquid_glass_refraction_width") {
        sp.getFloat("sp_liquid_glass_refraction_width", 1.0f)
    }

    override val liquidGlassContainments: Flow<Boolean> = preferenceFlow("sp_liquid_glass_containments") {
        sp.getBoolean("sp_liquid_glass_containments", true)
    }

    override val liquidGlassBottomNav: Flow<Boolean> = preferenceFlow("sp_liquid_glass_bottom_nav") {
        com.velunara.browser.ui.glass.GeckoGlassBackend.isBottomNavGlassEnabled(sp, application)
    }

    override val liquidGlassAddressBar: Flow<Boolean> = preferenceFlow("sp_liquid_glass_address_bar") {
        com.velunara.browser.ui.glass.GeckoGlassBackend.isAddressBarGlassEnabled(sp, application)
    }

    override val liquidGlassOverflowBlurBg: Flow<Boolean> = preferenceFlow("sp_overflow_menu_blur_bg") {
        sp.getBoolean("sp_overflow_menu_blur_bg", true)
    }

    override val liquidGlassBgMode: Flow<String> = preferenceFlow("sp_liquid_glass_bg_mode") {
        val mode = sp.getString("sp_liquid_glass_bg_mode", "BLOOM_GLASS") ?: "BLOOM_GLASS"
        if (mode == "STRIDE" || mode == "MORPHING") "BLOOM_GLASS" else mode
    }

    override val liquidGlassBgImageUri: Flow<String> = preferenceFlow("sp_liquid_glass_bg_image_uri") {
        sp.getString("sp_liquid_glass_bg_image_uri", "") ?: ""
    }

    override val liquidGlassBgDim: Flow<Float> = preferenceFlow("sp_liquid_glass_bg_dim") {
        sp.getFloat("sp_liquid_glass_bg_dim", 0.35f)
    }

    override val liquidGlassBgBlur: Flow<Float> = preferenceFlow("sp_liquid_glass_bg_blur") {
        sp.getFloat("sp_liquid_glass_bg_blur", 16f)
    }

    // Search & Homepage
    override val searchEngineIndex: Flow<String> = preferenceFlow("sp_search_engine") {
        sp.getString("sp_search_engine", "0") ?: "0"
    }

    override val homepageType: Flow<String> = preferenceFlow("sp_home_type") {
        sp.getString("sp_home_type", "0") ?: "0"
    }

    override val customHomepageUrl: Flow<String> = preferenceFlow("sp_custom_homepage_url") {
        sp.getString("sp_custom_homepage_url", "https://google.com") ?: "https://google.com"
    }

    override val backgroundPlay: Flow<Boolean> = preferenceFlow("sp_background_play") {
        sp.getBoolean("sp_background_play", false)
    }

    override val autoPip: Flow<Boolean> = preferenceFlow("sp_auto_pip") {
        sp.getBoolean("sp_auto_pip", true)
    }

    override val forceDarkMode: Flow<Boolean> = preferenceFlow("sp_force_dark_mode") {
        sp.getBoolean("sp_force_dark_mode", false)
    }

    override val enableLiveSuggestions: Flow<Boolean> = preferenceFlow("sp_enable_live_suggestions") {
        sp.getBoolean("sp_enable_live_suggestions", true)
    }

    override val searchSuggestionsPrivate: Flow<Boolean> = preferenceFlow("sp_search_suggestions_private") {
        sp.getBoolean("sp_search_suggestions_private", false)
    }

    override val showSearchEngineSelectorInOmnibox: Flow<Boolean> = preferenceFlow("sp_show_search_engine_selector_in_omnibox") {
        sp.getBoolean("sp_show_search_engine_selector_in_omnibox", true)
    }

    // Privacy & Security
    override val adBlockEnabled: Flow<Boolean> = preferenceFlow(setOf("sp_ad_block", "profileStandard_adBlock")) {
        sp.getBoolean("sp_ad_block", sp.getBoolean("profileStandard_adBlock", true))
    }

    override val blockThirdPartyCookies: Flow<Boolean> = preferenceFlow(setOf("sp_block_third_party_cookies", "profileStandard_cookiesThirdParty")) {
        if (sp.contains("sp_block_third_party_cookies")) {
            sp.getBoolean("sp_block_third_party_cookies", false)
        } else if (sp.contains("profileStandard_cookiesThirdParty")) {
            !sp.getBoolean("profileStandard_cookiesThirdParty", true)
        } else {
            false
        }
    }

    override val totalCookieProtection: Flow<Boolean> = preferenceFlow(setOf("sp_total_cookie_protection", "sp_cookies_isolate")) {
        sp.getBoolean("sp_total_cookie_protection", sp.getBoolean("sp_cookies_isolate", true))
    }

    override val cookieBannerAutoReject: Flow<Boolean> = preferenceFlow(setOf("sp_cookie_banner_auto_reject", "velunara_builtin_consent_manager")) {
        sp.getBoolean("sp_cookie_banner_auto_reject", sp.getBoolean("velunara_builtin_consent_manager", true))
    }

    override val etpStrict: Flow<Boolean> = preferenceFlow("sp_etp_strict") {
        sp.getBoolean("sp_etp_strict", false)
    }

    override val biometricTabLock: Flow<Boolean> = preferenceFlow("sp_biometric_incognito_tab_lock") {
        sp.getBoolean("sp_biometric_incognito_tab_lock", false)
    }

    override val sessionPartitioning: Flow<Boolean> = preferenceFlow("sp_session_partitioning") {
        sp.getBoolean("sp_session_partitioning", true)
    }

    override val fingerprintProtection: Flow<Boolean> = preferenceFlow(setOf("sp_fingerprint_protection", "profileStandard_fingerPrintProtection")) {
        sp.getBoolean("sp_fingerprint_protection", sp.getBoolean("profileStandard_fingerPrintProtection", false))
    }

    override val webrtcProtection: Flow<Boolean> = preferenceFlow(setOf("sp_webrtc_protection", "profileStandard_webrtcProtection")) {
        sp.getBoolean("sp_webrtc_protection", sp.getBoolean("profileStandard_webrtcProtection", true))
    }

    override val dntGpc: Flow<Boolean> = preferenceFlow(setOf("sp_dnt_gpc", "profileStandard_dnt")) {
        sp.getBoolean("sp_dnt_gpc", sp.getBoolean("profileStandard_dnt", true))
    }

    override val trimReferrers: Flow<Boolean> = preferenceFlow("sp_trim_referrers") {
        sp.getBoolean("sp_trim_referrers", true)
    }

    override val webauthnEnabled: Flow<Boolean> = preferenceFlow("sp_webauthn_enabled") {
        sp.getBoolean("sp_webauthn_enabled", true)
    }

    override val httpsOnly: Flow<Boolean> = preferenceFlow(setOf("sp_https_only", "profileStandard_httpsOnly")) {
        sp.getBoolean("sp_https_only", sp.getBoolean("profileStandard_httpsOnly", false))
    }

    override val javaScriptEnabled: Flow<Boolean> = preferenceFlow(setOf("sp_javascript", "profileStandard_javascript")) {
        sp.getBoolean("sp_javascript", sp.getBoolean("profileStandard_javascript", true))
    }

    override val blockPopups: Flow<Boolean> = preferenceFlow(setOf("sp_block_popups", "profileStandard_javascriptPopUp")) {
        sp.getBoolean("sp_block_popups", sp.getBoolean("profileStandard_javascriptPopUp", true))
    }

    override val openRedirectsInBackground: Flow<Boolean> = preferenceFlow("sp_open_redirects_in_background") {
        sp.getBoolean("sp_open_redirects_in_background", false)
    }

    override val privacyProfile: Flow<String> = preferenceFlow("sp_privacy_profile") {
        sp.getString("sp_privacy_profile", "STANDARD") ?: "STANDARD"
    }

    override val webglEnabled: Flow<Boolean> = preferenceFlow(setOf("sp_webgl_enabled", "sp_webgl_disabled")) {
        sp.getBoolean("sp_webgl_enabled", !sp.getBoolean("sp_webgl_disabled", false))
    }

    override val privateDnsMode: Flow<String> = preferenceFlow("sp_private_dns_mode") {
        sp.getString("sp_private_dns_mode", "OFF") ?: "OFF"
    }

    override val customDohUrl: Flow<String> = preferenceFlow(setOf("sp_custom_doh_url", "sp_private_dns_custom_url")) {
        sp.getString("sp_custom_doh_url", sp.getString("sp_private_dns_custom_url", "")) ?: ""
    }

    override val nextDnsProfileId: Flow<String> = preferenceFlow("sp_nextdns_profile_id") {
        sp.getString("sp_nextdns_profile_id", "") ?: ""
    }

    override val bounceTracking: Flow<Boolean> = preferenceFlow("sp_bounce_tracking") {
        sp.getBoolean("sp_bounce_tracking", false)
    }

    override val canvasLetterboxing: Flow<Boolean> = preferenceFlow("sp_canvas_letterboxing") {
        sp.getBoolean("sp_canvas_letterboxing", false)
    }

    override val drmEnabled: Flow<Boolean> = preferenceFlow("sp_drm") {
        sp.getBoolean("sp_drm", true)
    }

    override val loginAutofillEnabled: Flow<Boolean> = preferenceFlow("sp_login_autofill_enabled") {
        sp.getBoolean("sp_login_autofill_enabled", true)
    }

    override val fetchShortcutFavicons: Flow<Boolean> = preferenceFlow("sp_fetch_shortcut_favicons") {
        sp.getBoolean("sp_fetch_shortcut_favicons", true)
    }

    override val clearOnExit: Flow<Boolean> = preferenceFlow(setOf("sp_clear_quit", "sp_clear_on_exit")) {
        sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)
    }

    // Accessibility & Display
    override val immersiveFullScreen: Flow<Boolean> = preferenceFlow("sp_immersive_fullscreen") {
        sp.getBoolean("sp_immersive_fullscreen", false)
    }

    override val touchHaptics: Flow<Boolean> = preferenceFlow("sp_touch_haptics") {
        sp.getBoolean("sp_touch_haptics", true)
    }

    override val scrollHaptics: Flow<Boolean> = preferenceFlow("sp_scroll_haptics") {
        sp.getBoolean("sp_scroll_haptics", true)
    }

    override val predictiveBack: Flow<Boolean> = preferenceFlow(VelunaraPredictiveJunction.KEY_PREDICTIVE_BACK_ENABLED) {
        sp.getBoolean(VelunaraPredictiveJunction.KEY_PREDICTIVE_BACK_ENABLED, true)
    }

    override val depthBlur: Flow<Boolean> = preferenceFlow(VelunaraPredictiveJunction.KEY_DEPTH_BLUR_ENABLED) {
        sp.getBoolean(VelunaraPredictiveJunction.KEY_DEPTH_BLUR_ENABLED, true)
    }

    override val predictiveBackStyle: Flow<com.velunara.browser.predictive.VelunaraBackStyle> =
        preferenceFlow(VelunaraPredictiveJunction.KEY_BACK_STYLE) {
            com.velunara.browser.predictive.VelunaraBackStyle.fromKey(sp.getString(VelunaraPredictiveJunction.KEY_BACK_STYLE, null))
        }

    override val predictiveBackExitDirection: Flow<com.velunara.browser.predictive.VelunaraBackExitDirection> =
        preferenceFlow(VelunaraPredictiveJunction.KEY_BACK_EXIT_DIRECTION) {
            com.velunara.browser.predictive.VelunaraBackExitDirection.fromKey(sp.getString(VelunaraPredictiveJunction.KEY_BACK_EXIT_DIRECTION, null))
        }

    override val fontSizeScale: Flow<Float> = preferenceFlow("sp_font_size_scale") {
        sp.getFloat("sp_font_size_scale", 1.0f)
    }

    override val zoomLevelScale: Flow<Float> = preferenceFlow("sp_zoom_level_scale") {
        sp.getFloat("sp_zoom_level_scale", 1.0f)
    }

    override val forceZoom: Flow<Boolean> = preferenceFlow("sp_force_enable_zoom") {
        sp.getBoolean("sp_force_enable_zoom", true)
    }

    override val readerModeDetection: Flow<Boolean> = preferenceFlow("sp_reader_mode_detection") {
        sp.getBoolean("sp_reader_mode_detection", true)
    }

    override val caretBrowsing: Flow<Boolean> = preferenceFlow("sp_caret_browsing") {
        sp.getBoolean("sp_caret_browsing", false)
    }

    override val touchpadSwipeNav: Flow<Boolean> = preferenceFlow("sp_touchpad_swipe_nav") {
        sp.getBoolean("sp_touchpad_swipe_nav", true)
    }

    override val addressBarSwipeTabs: Flow<Boolean> = preferenceFlow("sp_address_bar_swipe_tabs") {
        sp.getBoolean("sp_address_bar_swipe_tabs", true)
    }

    override val addressBarQuickActions: Flow<Boolean> = preferenceFlow("sp_address_bar_quick_actions") {
        sp.getBoolean("sp_address_bar_quick_actions", true)
    }

    override val addressBarHeight: Flow<String> = preferenceFlow("sp_address_bar_height") {
        com.velunara.browser.ui.components.AddressBarHeight.fromPref(sp.getString("sp_address_bar_height", null)).pref
    }

    override val addressBarAction: Flow<String> = preferenceFlow(setOf("sp_address_bar_action", "sp_ai_search_address_bar")) {
        sp.getString("sp_address_bar_action", if (sp.getBoolean("sp_ai_search_address_bar", true)) "AI" else "NONE") ?: "AI"
    }

    override val addressBarStyle: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_ADDRESS_BAR_STYLE) {
        sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_ADDRESS_BAR_STYLE, com.velunara.browser.ui.components.BarPrefs.STYLE_CLASSIC) ?: com.velunara.browser.ui.components.BarPrefs.STYLE_CLASSIC
    }

    override val mergeLeading: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_LEADING) {
        sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_LEADING, com.velunara.browser.ui.components.BarPrefs.DEFAULT_MERGE_LEADING) ?: com.velunara.browser.ui.components.BarPrefs.DEFAULT_MERGE_LEADING
    }

    override val mergeTrailing: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_TRAILING) {
        sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_TRAILING, com.velunara.browser.ui.components.BarPrefs.DEFAULT_MERGE_TRAILING) ?: com.velunara.browser.ui.components.BarPrefs.DEFAULT_MERGE_TRAILING
    }

    override val mergeLayout: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_LAYOUT) {
        sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_LAYOUT, com.velunara.browser.ui.components.BarPrefs.LAYOUT_SINGLE) ?: com.velunara.browser.ui.components.BarPrefs.LAYOUT_SINGLE
    }

    override val barCollapseStyle: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_BAR_COLLAPSE_STYLE) {
        sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_BAR_COLLAPSE_STYLE, com.velunara.browser.ui.components.BarPrefs.COLLAPSE_PILL) ?: com.velunara.browser.ui.components.BarPrefs.COLLAPSE_PILL
    }

    override val hideBarsOnScroll: Flow<Boolean> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_HIDE_BARS_ON_SCROLL) {
        sp.getBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_HIDE_BARS_ON_SCROLL, true)
    }

    override val addressBarExtensionChips: Flow<Boolean> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_EXTENSION_CHIPS) {
        sp.getBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_EXTENSION_CHIPS, true)
    }

    override val showNavLabels: Flow<Boolean> = preferenceFlow(com.velunara.browser.ui.components.BarSettings.KEY_SHOW_NAV_LABELS) {
        sp.getBoolean(com.velunara.browser.ui.components.BarSettings.KEY_SHOW_NAV_LABELS, true)
    }

    override val urlDisplayMode: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_URL_DISPLAY_MODE) {
        com.velunara.browser.ui.components.UrlDisplayMode.fromPref(sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_URL_DISPLAY_MODE, null)).pref
    }

    override val barProgressStyle: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_PROGRESS_STYLE) {
        com.velunara.browser.ui.components.BarProgressStyle.fromPref(sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_PROGRESS_STYLE, null)).pref
    }

    override val classicOuterAction: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_CLASSIC_OUTER_ACTION) {
        com.velunara.browser.ui.components.ClassicOuterAction.fromPref(sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_CLASSIC_OUTER_ACTION, null)).pref
    }

    override val classicShowReload: Flow<Boolean> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_CLASSIC_SHOW_RELOAD) {
        sp.getBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_CLASSIC_SHOW_RELOAD, true)
    }

    override val navSearchStyle: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SEARCH_STYLE) {
        com.velunara.browser.ui.components.NavSearchButtonStyle.fromPref(sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SEARCH_STYLE, null)).pref
    }

    override val navSwipeTabs: Flow<Boolean> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SWIPE_TABS) {
        sp.getBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SWIPE_TABS, true)
    }

    override val navShowOnPages: Flow<Boolean> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SHOW_ON_PAGES) {
        sp.getBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SHOW_ON_PAGES, true)
    }

    override val navMidSlot: Flow<String> = preferenceFlow(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_MID_SLOT) {
        com.velunara.browser.ui.components.NavMidSlot.fromPref(sp.getString(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_MID_SLOT, null)).pref
    }

    // Miscellaneous
    override val appLanguage: Flow<String> = preferenceFlow("sp_app_language") {
        sp.getString("sp_app_language", "system") ?: "system"
    }

    override val matchWebsiteLanguage: Flow<Boolean> = preferenceFlow("sp_match_website_language") {
        sp.getBoolean("sp_match_website_language", true)
    }

    override val addressBarPosition: Flow<String> = preferenceFlow("sp_address_bar_position") {
        sp.getString("sp_address_bar_position", "TOP") ?: "TOP"
    }

    override val appLockEnabled: Flow<Boolean> = preferenceFlow("sp_app_lock_enabled") {
        sp.getBoolean("sp_app_lock_enabled", false)
    }

    override val appLockPasscode: Flow<String> = preferenceFlow("sp_app_lock_passcode") {
        sp.getString("sp_app_lock_passcode", "") ?: ""
    }

    override val doubleBackExit: Flow<Boolean> = preferenceFlow("sp_double_back_exit") {
        sp.getBoolean("sp_double_back_exit", true)
    }

    override val autoOpenApps: Flow<Boolean> = preferenceFlow("sp_auto_open_apps") {
        sp.getBoolean("sp_auto_open_apps", false)
    }

    override val customTabsEnabled: Flow<Boolean> = preferenceFlow("sp_custom_tabs_enabled") {
        sp.getBoolean("sp_custom_tabs_enabled", true)
    }

    override val customTabsEtp: Flow<Boolean> = preferenceFlow("sp_custom_tabs_etp") {
        sp.getBoolean("sp_custom_tabs_etp", true)
    }

    override val newMainMenuBeta: Flow<Boolean> = preferenceFlow("sp_new_main_menu_beta") {
        sp.getBoolean("sp_new_main_menu_beta", false)
    }

    override val checkUpdateOnLaunch: Flow<Boolean> = preferenceFlow("sp_check_update_on_launch") {
        sp.getBoolean("sp_check_update_on_launch", true)
    }

    override val torrentEngineMode: Flow<String> = preferenceFlow("sp_torrent_engine") {
        sp.getString("sp_torrent_engine", "1DM") ?: "1DM"
    }

    override val downloadManagerMode: Flow<String> = preferenceFlow(com.velunara.browser.unit.ExternalDownloadManagerHelper.PREF_DOWNLOAD_MANAGER_MODE) {
        sp.getString(com.velunara.browser.unit.ExternalDownloadManagerHelper.PREF_DOWNLOAD_MANAGER_MODE, com.velunara.browser.unit.ExternalDownloadManagerHelper.MODE_IN_APP) ?: com.velunara.browser.unit.ExternalDownloadManagerHelper.MODE_IN_APP
    }

    override val parallelDownloads: Flow<Boolean> = preferenceFlow(DownloadPrefs.KEY_PARALLEL_ENABLED) {
        sp.getBoolean(DownloadPrefs.KEY_PARALLEL_ENABLED, true)
    }

    override val parallelConnections: Flow<Int> = preferenceFlow(DownloadPrefs.KEY_PARALLEL_CONNECTIONS) {
        runCatching { sp.getInt(DownloadPrefs.KEY_PARALLEL_CONNECTIONS, 4) }.getOrDefault(4).coerceIn(2, 8)
    }

    override val smartDownloadRouting: Flow<Boolean> = preferenceFlow(DownloadPrefs.KEY_SMART_ROUTING) {
        sp.getBoolean(DownloadPrefs.KEY_SMART_ROUTING, false)
    }

    override val maxConcurrentDownloads: Flow<Int> = preferenceFlow(DownloadPrefs.KEY_MAX_CONCURRENT) {
        runCatching { sp.getInt(DownloadPrefs.KEY_MAX_CONCURRENT, DownloadPrefs.DEFAULT_MAX_CONCURRENT) }
            .getOrDefault(DownloadPrefs.DEFAULT_MAX_CONCURRENT).coerceIn(1, DownloadPrefs.MAX_CONCURRENT_LIMIT)
    }

    override val wifiOnlyDownloads: Flow<Boolean> = preferenceFlow(DownloadPrefs.KEY_WIFI_ONLY) {
        sp.getBoolean(DownloadPrefs.KEY_WIFI_ONLY, false)
    }

    override val downloadSpeedLimitKBps: Flow<Int> = preferenceFlow(DownloadPrefs.KEY_SPEED_LIMIT_KBPS) {
        runCatching { sp.getInt(DownloadPrefs.KEY_SPEED_LIMIT_KBPS, 0) }.getOrDefault(0).coerceAtLeast(0)
    }

    override val verifyDownloadChecksums: Flow<Boolean> = preferenceFlow(DownloadPrefs.KEY_VERIFY_CHECKSUM) {
        sp.getBoolean(DownloadPrefs.KEY_VERIFY_CHECKSUM, true)
    }

    override val postDownloadActionsJson: Flow<String> = preferenceFlow(DownloadPrefs.KEY_POST_ACTIONS) {
        sp.getString(DownloadPrefs.KEY_POST_ACTIONS, "") ?: ""
    }

    override val offerClipboardImport: Flow<Boolean> = preferenceFlow(DownloadPrefs.KEY_OFFER_CLIPBOARD) {
        sp.getBoolean(DownloadPrefs.KEY_OFFER_CLIPBOARD, false)
    }

    override val confirmDownloadDelete: Flow<Boolean> = preferenceFlow("sp_confirm_download_delete") {
        sp.getBoolean("sp_confirm_download_delete", true)
    }

    override val deleteDownloadFile: Flow<Boolean> = preferenceFlow("sp_delete_download_file") {
        sp.getBoolean("sp_delete_download_file", false)
    }

    override val autoPreviewDownloadedImages: Flow<Boolean> = preferenceFlow("sp_auto_preview_downloaded_images") {
        sp.getBoolean("sp_auto_preview_downloaded_images", true)
    }

    override val liveUpdates: Flow<Boolean> = preferenceFlow("sp_live_updates") {
        sp.getBoolean("sp_live_updates", true)
    }

    // Apple Duo (BETA) Animation
    override val appleDuoEnabled: Flow<Boolean> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_ENABLED) {
        sp.getBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_ENABLED, false)
    }

    override val appleDuoWebsites: Flow<Boolean> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_WEBSITES) {
        sp.getBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_WEBSITES, true)
    }

    override val appleDuoUseSensor: Flow<Boolean> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_USE_SENSOR) {
        sp.getBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_USE_SENSOR, true)
    }

    override val appleDuoManualTilt: Flow<Float> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_MANUAL_TILT) {
        sp.getFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_MANUAL_TILT, 0f)
    }

    override val appleDuoAutoRecenter: Flow<Boolean> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_AUTO_RECENTER) {
        sp.getBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_AUTO_RECENTER, true)
    }

    override val appleDuoEyeDistance: Flow<Float> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_EYE_DISTANCE) {
        sp.getFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_EYE_DISTANCE, 450f)
    }

    override val appleDuoBlurSpread: Flow<Float> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_BLUR_SPREAD) {
        sp.getFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_BLUR_SPREAD, 0.12f)
    }

    override val appleDuoDarkening: Flow<Float> = preferenceFlow(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_DARKENING) {
        sp.getFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_DARKENING, 0.015f)
    }

    // Setters
    override suspend fun setAppFont(font: AppFont) {
        VelunaraFontPrefs.setAppFont(sp, font)
    }

    override suspend fun setGsFlexPreset(preset: GSFlexPreset) {
        VelunaraFontPrefs.setGsFlexPreset(sp, preset)
    }

    override suspend fun setGsFlexSettings(settings: com.velunara.browser.ui.theme.GSFlexSettings) {
        VelunaraFontPrefs.setGsFlexSettings(sp, settings)
    }

    override suspend fun setGsFlexAxis(tier: FontTier, axis: FontAxes.Axis, value: Float) {
        VelunaraFontPrefs.setGsFlexAxis(sp, tier, axis, value)
    }

    override suspend fun setAllGsFlexAxes(axis: FontAxes.Axis, value: Float) {
        VelunaraFontPrefs.setAllGsFlexAxes(sp, axis, value)
    }

    override suspend fun resetGsFlexToPreset(preset: GSFlexPreset) {
        VelunaraFontPrefs.resetGsFlexToPreset(sp, preset)
    }

    override suspend fun setNunitoWeight(weight: Int) {
        VelunaraFontPrefs.setNunitoWeight(sp, weight)
    }

    override suspend fun setCustomFontAxis(tier: FontTier, axis: FontAxes.Axis, value: Float) {
        VelunaraFontPrefs.setCustomFontAxis(sp, tier, axis, value)
    }

    override suspend fun setAllCustomFontAxes(axis: FontAxes.Axis, value: Float) {
        VelunaraFontPrefs.setAllCustomFontAxes(sp, axis, value)
    }

    override suspend fun setCustomFontSettings(settings: CustomFontSettings) {
        VelunaraFontPrefs.setCustomFontSettings(sp, settings)
    }

    override suspend fun setFontAccentMode(mode: FontAccentMode) {
        VelunaraFontPrefs.setFontAccentMode(sp, mode)
    }

    override suspend fun setReaderFollowsAppFont(enabled: Boolean) {
        VelunaraFontPrefs.setReaderFollowsAppFont(sp, enabled)
    }

    override suspend fun resetAllFontSettings() {
        VelunaraFontPrefs.resetAll(sp)
    }

    override suspend fun setColorStyle(style: ColorStyle) {
        sp.edit().putString("sp_color_style", style.name).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setPaletteId(id: String) {
        sp.edit().putString("sp_palette_id", id).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        sp.edit().putBoolean("useDynamicColor", enabled).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setAmoledMode(enabled: Boolean) {
        sp.edit().putBoolean("sp_amoled", enabled).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setThemeConfig(config: ThemeConfig) {
        sp.edit().putString("sp_theme_config", config.name).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setFloatingTabBar(enabled: Boolean) {
        sp.edit().putBoolean("sp_floating_tab_bar", enabled).apply()
    }

    override suspend fun setExpressiveColors(enabled: Boolean) {
        sp.edit().putBoolean("sp_expressive_colors", enabled).apply()
    }

    override suspend fun setExpressiveBgShapes(enabled: Boolean) {
        sp.edit().putBoolean("sp_expressive_bg_shapes", enabled).apply()
    }

    override suspend fun setExpressiveShapes35(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.theme.VelunaraMaterialShapes.PREF_EXPRESSIVE_SHAPES_ENABLED, enabled).apply()
    }

    override suspend fun setBgShapeChangeMode(mode: String) {
        sp.edit().putString("sp_bg_shape_change_mode", mode).apply()
    }

    override suspend fun setBgShapeRotationMin(minutes: Int) {
        sp.edit().putInt("sp_bg_shape_rotation_min", minutes).apply()
    }

    override suspend fun setHighRefreshRate(enabled: Boolean) {
        sp.edit().putBoolean("sp_high_refresh_rate", enabled).apply()
    }

    override suspend fun setCustomFontName(name: String) {
        sp.edit().putString("sp_custom_font_name", name).apply()
    }

    override suspend fun setLaunchStyle(style: String) {
        val normalized = com.velunara.browser.compose.splash.VelunaraSplashState.normalizeLaunchStyle(style)
        sp.edit().putString(com.velunara.browser.compose.splash.VelunaraSplashState.PREF_LAUNCH_STYLE, normalized).apply()
    }

    override suspend fun setLaunchRippleEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_launch_ripple_enabled", enabled).apply()
    }

    override suspend fun setMotionBlurEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_motion_blur_enabled", enabled).apply()
    }

    override suspend fun setMotionBlurScale(scale: Float) {
        sp.edit().putFloat("sp_motion_blur_scale", scale).apply()
    }

    override suspend fun setLiquidGlassUnlocked(unlocked: Boolean) {
        sp.edit().putBoolean("sp_liquid_glass_unlocked", unlocked).apply()
    }

    override suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_liquid_glass_enabled", enabled).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setLiquidGlassAlpha(alpha: Float) {
        sp.edit().putFloat("sp_liquid_glass_alpha", alpha).apply()
        com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater.refresh(application)
    }

    override suspend fun setLiquidGlassSheen(sheen: Float) {
        sp.edit().putFloat("sp_liquid_glass_sheen", sheen).apply()
        try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(application) } catch (_: Throwable) {}
    }

    override suspend fun setLiquidGlassRefraction(strength: Float) {
        sp.edit().putFloat("sp_liquid_glass_refraction", strength.coerceIn(0f, 2f)).apply()
        try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(application) } catch (_: Throwable) {}
    }

    override suspend fun setLiquidGlassRefractionWidth(width: Float) {
        sp.edit().putFloat("sp_liquid_glass_refraction_width", width.coerceIn(0f, 2f)).apply()
        try { com.velunara.browser.widget.liquidglass.VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(application) } catch (_: Throwable) {}
    }

    override suspend fun setLiquidGlassContainments(enabled: Boolean) {
        sp.edit().putBoolean("sp_liquid_glass_containments", enabled).apply()
    }

    override suspend fun setLiquidGlassBottomNav(enabled: Boolean) {
        sp.edit().putBoolean("sp_liquid_glass_bottom_nav", enabled).apply()
    }

    override suspend fun setLiquidGlassAddressBar(enabled: Boolean) {
        sp.edit().putBoolean("sp_liquid_glass_address_bar", enabled).apply()
    }

    override suspend fun setLiquidGlassOverflowBlurBg(enabled: Boolean) {
        sp.edit().putBoolean("sp_overflow_menu_blur_bg", enabled).apply()
    }

    override suspend fun setLiquidGlassBgMode(mode: String) {
        sp.edit().putString("sp_liquid_glass_bg_mode", mode).apply()
    }

    override suspend fun setLiquidGlassBgImageUri(uri: String) {
        sp.edit().putString("sp_liquid_glass_bg_image_uri", uri).apply()
    }

    override suspend fun setLiquidGlassBgDim(dim: Float) {
        sp.edit().putFloat("sp_liquid_glass_bg_dim", dim).apply()
    }

    override suspend fun setLiquidGlassBgBlur(blur: Float) {
        sp.edit().putFloat("sp_liquid_glass_bg_blur", blur).apply()
    }

    override suspend fun setSearchEngineIndex(index: String) {
        // The Compose search-engine selector is authoritative. Disable the legacy
        // single custom-engine switch when the user explicitly selects a provider.
        sp.edit().putString("sp_search_engine", index).putBoolean("searchEngineSwitch", false).apply()
    }

    override suspend fun setHomepageType(type: String) {
        sp.edit().putString("sp_home_type", type).apply()
    }

    override suspend fun setCustomHomepageUrl(url: String) {
        sp.edit().putString("sp_custom_homepage_url", url).apply()
    }

    override suspend fun setBackgroundPlay(enabled: Boolean) {
        sp.edit().putBoolean("sp_background_play", enabled).apply()
    }

    override suspend fun setAutoPip(enabled: Boolean) {
        sp.edit().putBoolean("sp_auto_pip", enabled).apply()
    }

    override suspend fun setForceDarkMode(enabled: Boolean) {
        sp.edit()
            .putBoolean("sp_force_dark_mode", enabled)
            .putBoolean("velunara_builtin_dark_webpages", enabled)
            .apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setEnableLiveSuggestions(enabled: Boolean) {
        sp.edit().putBoolean("sp_enable_live_suggestions", enabled).apply()
    }

    override suspend fun setSearchSuggestionsPrivate(enabled: Boolean) {
        sp.edit().putBoolean("sp_search_suggestions_private", enabled).apply()
    }

    override suspend fun setShowSearchEngineSelectorInOmnibox(enabled: Boolean) {
        sp.edit().putBoolean("sp_show_search_engine_selector_in_omnibox", enabled).apply()
    }

    override suspend fun setAdBlockEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_ad_block", enabled)
            .putBoolean("profileStandard_adBlock", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setBlockThirdPartyCookies(enabled: Boolean) {
        sp.edit().putBoolean("sp_block_third_party_cookies", enabled)
            .putBoolean("profileStandard_cookiesThirdParty", !enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setTotalCookieProtection(enabled: Boolean) {
        sp.edit().putBoolean("sp_total_cookie_protection", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setCookieBannerAutoReject(enabled: Boolean) {
        sp.edit()
            .putBoolean("sp_cookie_banner_auto_reject", enabled)
            .putBoolean("velunara_builtin_consent_manager", enabled)
            .apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setEtpStrict(enabled: Boolean) {
        sp.edit().putBoolean("sp_etp_strict", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setBiometricTabLock(enabled: Boolean) {
        sp.edit().putBoolean("sp_biometric_incognito_tab_lock", enabled).apply()
    }

    override suspend fun setSessionPartitioning(enabled: Boolean) {
        sp.edit().putBoolean("sp_session_partitioning", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setFingerprintProtection(enabled: Boolean) {
        sp.edit().putBoolean("sp_fingerprint_protection", enabled)
            .putBoolean("profileStandard_fingerPrintProtection", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setWebrtcProtection(enabled: Boolean) {
        sp.edit().putBoolean("sp_webrtc_protection", enabled)
            .putBoolean("profileStandard_webrtcProtection", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setDntGpc(enabled: Boolean) {
        sp.edit().putBoolean("sp_dnt_gpc", enabled)
            .putBoolean("profileStandard_dnt", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setTrimReferrers(enabled: Boolean) {
        sp.edit().putBoolean("sp_trim_referrers", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setWebauthnEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_webauthn_enabled", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setHttpsOnly(enabled: Boolean) {
        sp.edit().putBoolean("sp_https_only", enabled)
            .putBoolean("profileStandard_httpsOnly", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setJavaScriptEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_javascript", enabled)
            .putBoolean("profileStandard_javascript", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setBlockPopups(enabled: Boolean) {
        sp.edit().putBoolean("sp_block_popups", enabled)
            .putBoolean("profileStandard_javascriptPopUp", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setOpenRedirectsInBackground(enabled: Boolean) {
        sp.edit().putBoolean("sp_open_redirects_in_background", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setPrivateDnsMode(mode: String) {
        sp.edit().putString("sp_private_dns_mode", mode).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setCustomDohUrl(url: String) {
        sp.edit().putString("sp_custom_doh_url", url).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setNextDnsProfileId(id: String) {
        sp.edit().putString("sp_nextdns_profile_id", id.trim()).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setPrivacyProfile(profile: String) {
        sp.edit().putString("sp_privacy_profile", profile).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setWebglEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_webgl_enabled", enabled)
            .putBoolean("sp_webgl_disabled", !enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setBounceTracking(enabled: Boolean) {
        sp.edit().putBoolean("sp_bounce_tracking", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setCanvasLetterboxing(enabled: Boolean) {
        sp.edit().putBoolean("sp_canvas_letterboxing", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setDrmEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_drm", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setLoginAutofillEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_login_autofill_enabled", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setFetchShortcutFavicons(enabled: Boolean) {
        sp.edit().putBoolean("sp_fetch_shortcut_favicons", enabled).apply()
    }

    override suspend fun setClearOnExit(enabled: Boolean) {
        sp.edit()
            .putBoolean("sp_clear_quit", enabled)
            .putBoolean("sp_clear_on_exit", enabled)
            .apply()
    }

    override suspend fun setCrossSiteTracking(strict: Boolean) {
        sp.edit()
            .putBoolean("sp_etp_strict", strict)
            .putBoolean("sp_total_cookie_protection", true)
            .putBoolean("sp_block_third_party_cookies", strict)
            .putBoolean("sp_session_partitioning", true)
            .putBoolean("sp_bounce_tracking", strict)
            .apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun resetPrivacyToRecommended() {
        sp.edit()
            .putString("sp_privacy_profile", "HARDENED")
            .putBoolean("sp_ad_block", true)
            .putBoolean("sp_block_third_party_cookies", false)
            .putBoolean("sp_total_cookie_protection", true)
            .putBoolean("sp_cookie_banner_auto_reject", true)
            .putBoolean("sp_etp_strict", false)
            .putBoolean("sp_biometric_incognito_tab_lock", false)
            .putBoolean("sp_session_partitioning", true)
            .putBoolean("sp_fingerprint_protection", false)
            .putBoolean("sp_webrtc_protection", true)
            .putBoolean("sp_dnt_gpc", true)
            .putBoolean("sp_trim_referrers", true)
            .putBoolean("sp_webauthn_enabled", true)
            .putBoolean("sp_https_only", false)
            .putBoolean("sp_javascript", true)
            .putBoolean("sp_block_popups", true)
            .putBoolean("sp_webgl_enabled", true)
            .putBoolean("sp_webgl_disabled", false)
            .putBoolean("sp_bounce_tracking", false)
            .putBoolean("sp_canvas_letterboxing", false)
            .putBoolean("sp_drm", true)
            .putBoolean("sp_login_autofill_enabled", true)
            .putBoolean("sp_fetch_shortcut_favicons", true)
            .putString("sp_private_dns_mode", "OFF")
            .putString("sp_custom_doh_url", "")
            .putString("sp_nextdns_profile_id", "")
            .putBoolean("sp_clear_quit", false)
            .putBoolean("sp_clear_on_exit", false)
            .apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setImmersiveFullScreen(enabled: Boolean) {
        sp.edit().putBoolean("sp_immersive_fullscreen", enabled).apply()
    }

    override suspend fun setTouchHaptics(enabled: Boolean) {
        sp.edit().putBoolean("sp_touch_haptics", enabled).apply()
    }

    override suspend fun setScrollHaptics(enabled: Boolean) {
        sp.edit().putBoolean("sp_scroll_haptics", enabled).apply()
    }

    override suspend fun setPredictiveBack(enabled: Boolean) {
        VelunaraPredictiveJunction.setPredictiveBackEnabled(sp, enabled)
    }

    override suspend fun setDepthBlur(enabled: Boolean) {
        VelunaraPredictiveJunction.setDepthBlurEnabled(sp, enabled)
    }

    override suspend fun setPredictiveBackStyle(style: com.velunara.browser.predictive.VelunaraBackStyle) {
        VelunaraPredictiveJunction.setBackStyle(sp, style)
    }

    override suspend fun setPredictiveBackExitDirection(direction: com.velunara.browser.predictive.VelunaraBackExitDirection) {
        VelunaraPredictiveJunction.setBackExitDirection(sp, direction)
    }

    override suspend fun setFontSizeScale(scale: Float) {
        sp.edit().putFloat("sp_font_size_scale", scale).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setZoomLevelScale(scale: Float) {
        sp.edit().putFloat("sp_zoom_level_scale", scale).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setForceZoom(enabled: Boolean) {
        sp.edit().putBoolean("sp_force_enable_zoom", enabled).apply()
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
    }

    override suspend fun setReaderModeDetection(enabled: Boolean) {
        sp.edit().putBoolean("sp_reader_mode_detection", enabled).apply()
    }

    override suspend fun setCaretBrowsing(enabled: Boolean) {
        sp.edit().putBoolean("sp_caret_browsing", enabled).apply()
    }

    override suspend fun setTouchpadSwipeNav(enabled: Boolean) {
        sp.edit().putBoolean("sp_touchpad_swipe_nav", enabled).apply()
    }

    override suspend fun setAddressBarSwipeTabs(enabled: Boolean) {
        sp.edit().putBoolean("sp_address_bar_swipe_tabs", enabled).apply()
    }

    override suspend fun setAddressBarQuickActions(enabled: Boolean) {
        sp.edit().putBoolean("sp_address_bar_quick_actions", enabled).apply()
    }

    override suspend fun setAddressBarHeight(height: String) {
        sp.edit().putString("sp_address_bar_height", height).apply()
    }

    override suspend fun setAddressBarAction(action: String) {
        sp.edit().putString("sp_address_bar_action", action).apply()
    }

    override suspend fun setAddressBarStyle(style: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_ADDRESS_BAR_STYLE, style).apply()
    }

    override suspend fun setMergeLeading(leading: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_LEADING, leading).apply()
    }

    override suspend fun setMergeTrailing(trailing: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_TRAILING, trailing).apply()
    }

    override suspend fun setMergeLayout(layout: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_MERGE_LAYOUT, layout).apply()
    }

    override suspend fun setBarCollapseStyle(style: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_BAR_COLLAPSE_STYLE, style).apply()
    }

    override suspend fun setHideBarsOnScroll(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_HIDE_BARS_ON_SCROLL, enabled).apply()
    }

    override suspend fun setAddressBarExtensionChips(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_EXTENSION_CHIPS, enabled).apply()
    }

    override suspend fun setShowNavLabels(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.components.BarSettings.KEY_SHOW_NAV_LABELS, enabled).apply()
    }

    override suspend fun setUrlDisplayMode(mode: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_URL_DISPLAY_MODE, mode).apply()
    }

    override suspend fun setBarProgressStyle(style: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_PROGRESS_STYLE, style).apply()
    }

    override suspend fun setClassicOuterAction(action: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_CLASSIC_OUTER_ACTION, action).apply()
    }

    override suspend fun setClassicShowReload(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_CLASSIC_SHOW_RELOAD, enabled).apply()
    }

    override suspend fun setNavSearchStyle(style: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SEARCH_STYLE, style).apply()
    }

    override suspend fun setNavSwipeTabs(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SWIPE_TABS, enabled).apply()
    }

    override suspend fun setNavShowOnPages(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_SHOW_ON_PAGES, enabled).apply()
    }

    override suspend fun setNavMidSlot(slot: String) {
        sp.edit().putString(com.velunara.browser.ui.components.BarPrefs.KEY_NAV_MID_SLOT, slot).apply()
    }

    override suspend fun setAppLanguage(language: String) {
        sp.edit().putString("sp_app_language", language).apply()
    }

    override suspend fun setMatchWebsiteLanguage(enabled: Boolean) {
        sp.edit().putBoolean("sp_match_website_language", enabled).apply()
    }

    override suspend fun setAddressBarPosition(position: String) {
        sp.edit().putString("sp_address_bar_position", position).apply()
    }

    override suspend fun setAppLockEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_app_lock_enabled", enabled).apply()
    }

    override suspend fun setAppLockPasscode(passcode: String) {
        val stored = if (passcode.isBlank()) "" else com.velunara.browser.security.BiometricLockManager.hashPasscode(passcode)
        sp.edit().putString("sp_app_lock_passcode", stored).apply()
    }

    override suspend fun setDoubleBackExit(enabled: Boolean) {
        sp.edit().putBoolean("sp_double_back_exit", enabled).apply()
    }

    override suspend fun setAutoOpenApps(enabled: Boolean) {
        sp.edit().putBoolean("sp_auto_open_apps", enabled).apply()
    }

    override suspend fun setCustomTabsEnabled(enabled: Boolean) {
        sp.edit().putBoolean("sp_custom_tabs_enabled", enabled).apply()
    }

    override suspend fun setCustomTabsEtp(enabled: Boolean) {
        sp.edit().putBoolean("sp_custom_tabs_etp", enabled).apply()
    }

    override suspend fun setNewMainMenuBeta(enabled: Boolean) {
        sp.edit().putBoolean("sp_new_main_menu_beta", enabled).apply()
    }

    override suspend fun setCheckUpdateOnLaunch(enabled: Boolean) {
        sp.edit().putBoolean("sp_check_update_on_launch", enabled).apply()
    }

    override suspend fun setTorrentEngineMode(mode: String) {
        sp.edit().putString("sp_torrent_engine", mode).apply()
    }

    override suspend fun setDownloadManagerMode(mode: String) {
        sp.edit().putString(com.velunara.browser.unit.ExternalDownloadManagerHelper.PREF_DOWNLOAD_MANAGER_MODE, mode).apply()
    }

    override suspend fun setParallelDownloads(enabled: Boolean) {
        sp.edit().putBoolean(DownloadPrefs.KEY_PARALLEL_ENABLED, enabled).apply()
    }

    override suspend fun setParallelConnections(count: Int) {
        sp.edit().putInt(DownloadPrefs.KEY_PARALLEL_CONNECTIONS, count.coerceIn(2, 8)).apply()
    }

    override suspend fun setSmartDownloadRouting(enabled: Boolean) {
        sp.edit().putBoolean(DownloadPrefs.KEY_SMART_ROUTING, enabled).apply()
    }

    override suspend fun setMaxConcurrentDownloads(count: Int) {
        sp.edit().putInt(DownloadPrefs.KEY_MAX_CONCURRENT, count.coerceIn(1, DownloadPrefs.MAX_CONCURRENT_LIMIT)).apply()
        com.velunara.browser.download.queue.DownloadQueueManager.settingsChanged(application)
    }

    override suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        sp.edit().putBoolean(DownloadPrefs.KEY_WIFI_ONLY, enabled).apply()
        com.velunara.browser.download.queue.DownloadQueueManager.settingsChanged(application)
    }

    override suspend fun setDownloadSpeedLimitKBps(kbps: Int) {
        val clamped = kbps.coerceAtLeast(0)
        sp.edit().putInt(DownloadPrefs.KEY_SPEED_LIMIT_KBPS, clamped).apply()
        com.velunara.browser.download.VelunaraBandwidthLimiter.setLimitKBps(clamped)
    }

    override suspend fun setVerifyDownloadChecksums(enabled: Boolean) {
        sp.edit().putBoolean(DownloadPrefs.KEY_VERIFY_CHECKSUM, enabled).apply()
    }

    override suspend fun setPostDownloadActionsJson(json: String) {
        sp.edit().putString(DownloadPrefs.KEY_POST_ACTIONS, json).apply()
    }

    override suspend fun setOfferClipboardImport(enabled: Boolean) {
        sp.edit().putBoolean(DownloadPrefs.KEY_OFFER_CLIPBOARD, enabled).apply()
    }

    override suspend fun setConfirmDownloadDelete(enabled: Boolean) {
        sp.edit().putBoolean("sp_confirm_download_delete", enabled).apply()
    }

    override suspend fun setDeleteDownloadFile(enabled: Boolean) {
        sp.edit().putBoolean("sp_delete_download_file", enabled).apply()
    }

    override suspend fun setAutoPreviewDownloadedImages(enabled: Boolean) {
        sp.edit().putBoolean("sp_auto_preview_downloaded_images", enabled).apply()
    }

    override suspend fun setLiveUpdates(enabled: Boolean) {
        sp.edit().putBoolean("sp_live_updates", enabled).apply()
    }

    override suspend fun setAppleDuoEnabled(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_ENABLED, enabled).apply()
    }

    override suspend fun setAppleDuoWebsites(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_WEBSITES, enabled).apply()
    }

    override suspend fun setAppleDuoUseSensor(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_USE_SENSOR, enabled).apply()
    }

    override suspend fun setAppleDuoManualTilt(tilt: Float) {
        sp.edit().putFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_MANUAL_TILT, tilt).apply()
    }

    override suspend fun setAppleDuoAutoRecenter(enabled: Boolean) {
        sp.edit().putBoolean(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_AUTO_RECENTER, enabled).apply()
    }

    override suspend fun setAppleDuoEyeDistance(distance: Float) {
        sp.edit().putFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_EYE_DISTANCE, distance).apply()
    }

    override suspend fun setAppleDuoBlurSpread(spread: Float) {
        sp.edit().putFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_BLUR_SPREAD, spread).apply()
    }

    override suspend fun setAppleDuoDarkening(darkening: Float) {
        sp.edit().putFloat(com.velunara.browser.appleduo.AppleDuoManager.PREF_KEY_DARKENING, darkening).apply()
    }
}
