package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.components.VelunaraSpring

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.browser.VelunaraAdBlockEngine
import com.velunara.browser.compose.settings.viewmodel.PrivacySettingsViewModel
import com.velunara.browser.passwords.VelunaraPasswordsScreen
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.scrollMotionBlur
import com.velunara.browser.ui.containment.*
import com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper
import com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper
import java.text.NumberFormat

/**
 * Unified Privacy & Security Screen (Stage 5 Consolidation)
 * Single coherent page in Velunara containment style organized into 7 core pillars:
 * 1. Ad & Tracker Blocking (live counter, master switch, filter lists, site exceptions whitelist)
 * 2. Tracking Protection (Standard/Strict segmented control, Total Cookie Protection, Unlinkable Session Partitioning)
 * 3. Fingerprinting Protection (Gecko RFP / FPP primary defense, Canvas/Audio randomization)
 * 4. Connection Security (HTTPS-Only, Private DNS / DoH, WebRTC leak shield, Privacy signals GPC+DNT, Strict referrer trimming)
 * 5. Site Permissions & Content (Popups, GDPR cookie banners, JavaScript)
 * 6. Private Browsing (Biometric lock, Clear on exit)
 * 7. Passwords & Passkeys (Unified Password manager & autofill vault)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacySettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    onNavigateToAppLock: () -> Unit = {},
    viewModel: PrivacySettingsViewModel = hiltViewModel()
) {
    val privacyProfile by viewModel.privacyProfile.collectAsStateWithLifecycle()
    val adBlockEnabled by viewModel.adBlockEnabled.collectAsStateWithLifecycle()
    val blockThirdPartyCookies by viewModel.blockThirdPartyCookies.collectAsStateWithLifecycle()
    val totalCookieProtection by viewModel.totalCookieProtection.collectAsStateWithLifecycle()
    val cookieBannerAutoReject by viewModel.cookieBannerAutoReject.collectAsStateWithLifecycle()
    val etpStrict by viewModel.etpStrict.collectAsStateWithLifecycle()
    val biometricTabLock by viewModel.biometricTabLock.collectAsStateWithLifecycle()
    val sessionPartitioning by viewModel.sessionPartitioning.collectAsStateWithLifecycle()
    val fingerprintProtection by viewModel.fingerprintProtection.collectAsStateWithLifecycle()
    val webrtcProtection by viewModel.webrtcProtection.collectAsStateWithLifecycle()
    val dntGpc by viewModel.dntGpc.collectAsStateWithLifecycle()
    val trimReferrers by viewModel.trimReferrers.collectAsStateWithLifecycle()
    val webauthnEnabled by viewModel.webauthnEnabled.collectAsStateWithLifecycle()
    val webglEnabled by viewModel.webglEnabled.collectAsStateWithLifecycle()
    val httpsOnly by viewModel.httpsOnly.collectAsStateWithLifecycle()
    val javaScriptEnabled by viewModel.javaScriptEnabled.collectAsStateWithLifecycle()
    val blockPopups by viewModel.blockPopups.collectAsStateWithLifecycle()
    val privateDnsMode by viewModel.privateDnsMode.collectAsStateWithLifecycle()
    val customDohUrl by viewModel.customDohUrl.collectAsStateWithLifecycle()
    val nextDnsProfileId by viewModel.nextDnsProfileId.collectAsStateWithLifecycle()
    val bounceTracking by viewModel.bounceTracking.collectAsStateWithLifecycle()
    val canvasLetterboxing by viewModel.canvasLetterboxing.collectAsStateWithLifecycle()
    val drmEnabled by viewModel.drmEnabled.collectAsStateWithLifecycle()
    val loginAutofillEnabled by viewModel.loginAutofillEnabled.collectAsStateWithLifecycle()
    val fetchShortcutFavicons by viewModel.fetchShortcutFavicons.collectAsStateWithLifecycle()
    val clearOnExit by viewModel.clearOnExit.collectAsStateWithLifecycle()

    PrivacySettingsScreenContent(
        privacyProfile = privacyProfile,
        adBlockEnabled = adBlockEnabled,
        blockThirdPartyCookies = blockThirdPartyCookies,
        totalCookieProtection = totalCookieProtection,
        cookieBannerAutoReject = cookieBannerAutoReject,
        etpStrict = etpStrict,
        biometricTabLock = biometricTabLock,
        sessionPartitioning = sessionPartitioning,
        fingerprintProtection = fingerprintProtection,
        webrtcProtection = webrtcProtection,
        dntGpc = dntGpc,
        trimReferrers = trimReferrers,
        webauthnEnabled = webauthnEnabled,
        webglEnabled = webglEnabled,
        httpsOnly = httpsOnly,
        javaScriptEnabled = javaScriptEnabled,
        blockPopups = blockPopups,
        privateDnsMode = privateDnsMode,
        customDohUrl = customDohUrl,
        nextDnsProfileId = nextDnsProfileId,
        bounceTracking = bounceTracking,
        canvasLetterboxing = canvasLetterboxing,
        drmEnabled = drmEnabled,
        loginAutofillEnabled = loginAutofillEnabled,
        fetchShortcutFavicons = fetchShortcutFavicons,
        clearOnExit = clearOnExit,
        onPrivacyProfileChange = viewModel::setPrivacyProfile,
        onAdBlockEnabledChange = viewModel::setAdBlockEnabled,
        onBlockThirdPartyCookiesChange = viewModel::setBlockThirdPartyCookies,
        onTotalCookieProtectionChange = viewModel::setTotalCookieProtection,
        onCrossSiteTrackingChange = viewModel::setCrossSiteTracking,
        onCookieBannerAutoRejectChange = viewModel::setCookieBannerAutoReject,
        onEtpStrictChange = viewModel::setEtpStrict,
        onBiometricTabLockChange = viewModel::setBiometricTabLock,
        onSessionPartitioningChange = viewModel::setSessionPartitioning,
        onFingerprintProtectionChange = viewModel::setFingerprintProtection,
        onWebrtcProtectionChange = viewModel::setWebrtcProtection,
        onDntGpcChange = viewModel::setDntGpc,
        onTrimReferrersChange = viewModel::setTrimReferrers,
        onWebauthnEnabledChange = viewModel::setWebauthnEnabled,
        onWebglEnabledChange = viewModel::setWebglEnabled,
        onHttpsOnlyChange = viewModel::setHttpsOnly,
        onJavaScriptEnabledChange = viewModel::setJavaScriptEnabled,
        onBlockPopupsChange = viewModel::setBlockPopups,
        onPrivateDnsModeChange = viewModel::setPrivateDnsMode,
        onCustomDohUrlChange = viewModel::setCustomDohUrl,
        onNextDnsProfileIdChange = viewModel::setNextDnsProfileId,
        onBounceTrackingChange = viewModel::setBounceTracking,
        onCanvasLetterboxingChange = viewModel::setCanvasLetterboxing,
        onDrmEnabledChange = viewModel::setDrmEnabled,
        onLoginAutofillEnabledChange = viewModel::setLoginAutofillEnabled,
        onFetchShortcutFaviconsChange = viewModel::setFetchShortcutFavicons,
        onClearOnExitChange = viewModel::setClearOnExit,
        onResetPrivacyToRecommended = viewModel::resetPrivacyToRecommended,
        onNavigateBack = onNavigateBack,
        onNavigateToAppLock = onNavigateToAppLock,
        targetHighlightItemId = targetHighlightItemId,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivacySettingsScreenContent(
    privacyProfile: String = "STANDARD",
    adBlockEnabled: Boolean,
    blockThirdPartyCookies: Boolean,
    totalCookieProtection: Boolean = true,
    cookieBannerAutoReject: Boolean = true,
    etpStrict: Boolean = false,
    biometricTabLock: Boolean = false,
    sessionPartitioning: Boolean = true,
    fingerprintProtection: Boolean,
    webrtcProtection: Boolean,
    dntGpc: Boolean,
    trimReferrers: Boolean,
    webauthnEnabled: Boolean = true,
    webglEnabled: Boolean = true,
    httpsOnly: Boolean,
    javaScriptEnabled: Boolean,
    blockPopups: Boolean,
    privateDnsMode: String,
    customDohUrl: String,
    nextDnsProfileId: String = "",
    bounceTracking: Boolean = false,
    canvasLetterboxing: Boolean = false,
    drmEnabled: Boolean = true,
    loginAutofillEnabled: Boolean = true,
    fetchShortcutFavicons: Boolean = true,
    clearOnExit: Boolean = false,
    onPrivacyProfileChange: (String) -> Unit = {},
    onAdBlockEnabledChange: (Boolean) -> Unit,
    onBlockThirdPartyCookiesChange: (Boolean) -> Unit,
    onTotalCookieProtectionChange: (Boolean) -> Unit = {},
    onCrossSiteTrackingChange: (Boolean) -> Unit = {},
    onCookieBannerAutoRejectChange: (Boolean) -> Unit = {},
    onEtpStrictChange: (Boolean) -> Unit = {},
    onBiometricTabLockChange: (Boolean) -> Unit = {},
    onSessionPartitioningChange: (Boolean) -> Unit = {},
    onFingerprintProtectionChange: (Boolean) -> Unit,
    onWebrtcProtectionChange: (Boolean) -> Unit,
    onDntGpcChange: (Boolean) -> Unit,
    onTrimReferrersChange: (Boolean) -> Unit,
    onWebauthnEnabledChange: (Boolean) -> Unit = {},
    onWebglEnabledChange: (Boolean) -> Unit = {},
    onHttpsOnlyChange: (Boolean) -> Unit,
    onJavaScriptEnabledChange: (Boolean) -> Unit,
    onBlockPopupsChange: (Boolean) -> Unit,
    onPrivateDnsModeChange: (String) -> Unit,
    onCustomDohUrlChange: (String) -> Unit,
    onNextDnsProfileIdChange: (String) -> Unit = {},
    onBounceTrackingChange: (Boolean) -> Unit = {},
    onCanvasLetterboxingChange: (Boolean) -> Unit = {},
    onDrmEnabledChange: (Boolean) -> Unit = {},
    onLoginAutofillEnabledChange: (Boolean) -> Unit = {},
    onFetchShortcutFaviconsChange: (Boolean) -> Unit = {},
    onClearOnExitChange: (Boolean) -> Unit = {},
    onResetPrivacyToRecommended: () -> Unit = {},
    onNavigateBack: () -> Unit,
    onNavigateToAppLock: () -> Unit = {},
    targetHighlightItemId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val ambientWallpaper = LocalVelunaraGlassWallpaper.current
    val wallpaper = ambientWallpaper ?: rememberVelunaraGlassWallpaper()
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")

    var showPasswordsScreen by remember { mutableStateOf(false) }
    var showAdBlockSettings by remember { mutableStateOf(false) }
    var showWhitelistDialog by remember { mutableStateOf(false) }
    var showDeleteScreenDialog by remember { mutableStateOf(false) }
    var showResetPrivacyDialog by remember { mutableStateOf(false) }
    var whitelistDomainInput by remember { mutableStateOf("") }
    var whitelistedDomainsState by remember { mutableStateOf(VelunaraAdBlockEngine.getWhitelistedDomains()) }

    val advancedHighlightIds = remember {
        listOf(
            "privacy_advanced",
            "privacy_etp",
            "privacy_cross_site",
            "privacy_cookies",
            "privacy_session_partitioning",
            "privacy_bounce_tracking",
            "privacy_fingerprinting",
            "privacy_letterboxing",
            "privacy_webrtc",
            "privacy_dnt_gpc",
            "privacy_trim_referrers",
            "privacy_webgl",
            "privacy_webauthn",
            "privacy_drm",
            "privacy_autofill",
            "privacy_shortcut_favicons",
            "privacy_private_dns",
            "privacy_javascript",
        )
    }
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(targetHighlightItemId) {
        val target = targetHighlightItemId?.trim()?.lowercase().orEmpty()
        if (target.isNotEmpty() && advancedHighlightIds.any { id ->
                id == target || target.contains(id) || id.contains(target)
            }
        ) {
            advancedExpanded = true
        }
    }

    if (showResetPrivacyDialog) {
        VelunaraAlertDialog(
            onDismissRequest = { showResetPrivacyDialog = false },
            title = stringResource(R.string.pv_reset_privacy_to_recommended),
            confirmText = stringResource(R.string.pv_reset),
            onConfirm = {
                showResetPrivacyDialog = false
                onResetPrivacyToRecommended()
                VelunaraAdBlockEngine.setAdBlockEnabled(context, true)
            },
            dismissText = stringResource(R.string.ui_cancel),
            onDismiss = { showResetPrivacyDialog = false },
            icon = Icons.Rounded.RestartAlt,
            content = {
                Text(
                    stringResource(R.string.pv_restore_default_hardened_profile_trackin),
                    style = VelunaraText.dialogBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        )
    }

    val totalBlockedCount = remember(adBlockEnabled) {
        VelunaraAdBlockEngine.getTotalBlockedCount()
    }

    if (showWhitelistDialog) {
        VelunaraAlertDialog(
            onDismissRequest = { showWhitelistDialog = false },
            title = stringResource(R.string.ui_adblock_domain_whitelist),
            confirmText = stringResource(R.string.ui_done),
            onConfirm = { showWhitelistDialog = false },
            dismissText = null,
            icon = Icons.Rounded.FilterList,
            content = {
                Text(
                    stringResource(R.string.ui_domains_added_here_will_bypass),
                    style = VelunaraText.dialogBody,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextField(
                        value = whitelistDomainInput,
                        onValueChange = { whitelistDomainInput = it },
                        placeholder = { Text("example.com") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        )
                    )
                    Button(
                        onClick = {
                            if (whitelistDomainInput.isNotBlank()) {
                                VelunaraAdBlockEngine.addDomainToWhitelist(context, whitelistDomainInput.trim())
                                whitelistedDomainsState = VelunaraAdBlockEngine.getWhitelistedDomains()
                                whitelistDomainInput = ""
                            }
                        },
                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp)
                    ) {
                        Text(stringResource(R.string.ui_add))
                    }
                }

                if (whitelistedDomainsState.isEmpty()) {
                    Text(
                        stringResource(R.string.ui_no_whitelisted_domains),
                        style = VelunaraText.emptyState,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        whitelistedDomainsState.forEach { domain ->
                            InputChip(
                                selected = true,
                                onClick = {
                                    VelunaraAdBlockEngine.removeDomainFromWhitelist(context, domain)
                                    whitelistedDomainsState = VelunaraAdBlockEngine.getWhitelistedDomains()
                                },
                                label = { Text(domain, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.ui_remove),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        )
    }

    CompositionLocalProvider(LocalVelunaraGlassWallpaper provides wallpaper) {
        val passwordsActivity = context as? ComponentActivity
        val hasAdBlockSub = showAdBlockSettings
        val hasPasswordsSub = showPasswordsScreen && passwordsActivity != null
        // AdBlock Settings and Password Manager are real sub-pages: this page stays composed
        // (and blurred / dimmed by the sub-page's own back gesture) behind them.
        com.velunara.browser.predictive.VelunaraSubPageHost(
            visible = hasAdBlockSub || hasPasswordsSub,
            onBack = {
                if (hasAdBlockSub) {
                    showAdBlockSettings = false
                    whitelistedDomainsState = VelunaraAdBlockEngine.getWhitelistedDomains()
                } else {
                    showPasswordsScreen = false
                }
            },
            modifier = modifier,
            subPage = {
                if (hasAdBlockSub) {
                    VelunaraAdBlockSettingsScreen(
                        onNavigateBack = {
                            showAdBlockSettings = false
                            whitelistedDomainsState = VelunaraAdBlockEngine.getWhitelistedDomains()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (hasPasswordsSub && passwordsActivity != null) {
                    VelunaraPasswordsScreen(
                        activity = passwordsActivity,
                        onNavigateBack = { showPasswordsScreen = false },
                        embedded = true
                    )
                }
            },
            parent = {
        Box(modifier = Modifier.fillMaxSize()) {
            com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
                modifier = Modifier.fillMaxSize(),
                pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "privacy_settings", modifier = Modifier.fillMaxSize()) },
                header = { headerModifier, headerBackdrop ->
                    ExpressiveHeader(
                        modifier = headerModifier,
                        backdrop = headerBackdrop,
                        title = stringResource(R.string.settings_cat_privacy),
                        subtitle = stringResource(R.string.screen_privacy_subtitle),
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
                    // 1. Privacy Profile (Standard / Hardened / Strict)
                    VelunaraSettingsSection(
                        title = stringResource(R.string.pv_privacy_profile),
                        icon = Icons.Rounded.Security,
                        cardId = "privacy_profile",
                        targetHighlightId = targetHighlightItemId
                    ) {
                        val profileOptions = listOf(
                            Triple(
                                "STANDARD",
                                stringResource(R.string.pv_standard),
                                stringResource(R.string.pv_balanced_privacy_protections_with_maximu)
                            ),
                            Triple(
                                "HARDENED",
                                stringResource(R.string.pv_hardened_recommended),
                                stringResource(R.string.pv_arkenfox_baseline_with_webrtc_leak_defen)
                            ),
                            Triple(
                                "STRICT",
                                stringResource(R.string.pv_strict),
                                stringResource(R.string.pv_tor_style_resist_fingerprinting_strict_o)
                            )
                        )
                        VelunaraGroup(rowCount = profileOptions.size) { index, position ->
                            val (key, title, subtitle) = profileOptions[index]
                            val isSelected = privacyProfile.equals(key, ignoreCase = true)
                            VelunaraGroupListRow(
                                position = position,
                                selected = isSelected,
                                onClick = { onPrivacyProfileChange(key) },
                                leading = {
                                    VelunaraGroupIconBadge(
                                        icon = when (key) {
                                            "STRICT" -> Icons.Rounded.PrivacyTip
                                            "HARDENED" -> Icons.Rounded.Security
                                            else -> Icons.Rounded.Shield
                                        },
                                        variant = if (isSelected) VelunaraBadgeVariant.PRIMARY else VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text(
                                        text = title,
                                        style = VelunaraText.rowTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subtitle,
                                        style = VelunaraText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // 2. Ad & Tracker Shield (Stats + Master Switch + Filter Lists + Site Exceptions)
                    VelunaraSettingsSection(
                        title = stringResource(R.string.pv_ad_tracker_shield),
                        icon = Icons.Rounded.Shield,
                        cardId = "privacy_adblock",
                        targetHighlightId = targetHighlightItemId
                    ) {
                        VelunaraHeroCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                VelunaraGroupIconBadge(
                                    icon = if (adBlockEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                    variant = if (adBlockEnabled) VelunaraBadgeVariant.PRIMARY else VelunaraBadgeVariant.SURFACE_TONAL,
                                    size = 48.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (adBlockEnabled) stringResource(R.string.pv_shields_actively_blocking) else stringResource(R.string.pv_shields_paused),
                                        style = VelunaraText.cardTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.privacy_ads_trackers_blocked, NumberFormat.getInstance().format(totalBlockedCount)),
                                        style = VelunaraText.cardBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.TOP,
                            title = stringResource(R.string.pv_ad_tracker_shield),
                            subtitle = stringResource(R.string.pv_intercepts_ads_analytics_and_third_party),
                            icon = Icons.Rounded.Block,
                            checked = adBlockEnabled,
                            onCheckedChange = { newValue ->
                                onAdBlockEnabledChange(newValue)
                                VelunaraAdBlockEngine.setAdBlockEnabled(context, newValue)
                            }
                        )

                        VelunaraGroupNavigationRow(
                            variant = privacyRowVariants[1],
                            title = stringResource(R.string.pv_filter_lists_rules),
                            subtitle = stringResource(R.string.pv_easylist_uassets_hagezi_and_custom_subsc),
                            position = VelunaraGroupPosition.MIDDLE,
                            onClick = { showAdBlockSettings = true },
                            leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null) }
                        )

                        VelunaraGroupNavigationRow(
                            variant = privacyRowVariants[2],
                            title = stringResource(R.string.pv_site_exceptions_whitelist),
                            subtitle = stringResource(R.string.privacy_domains_allowed, whitelistedDomainsState.size),
                            position = VelunaraGroupPosition.BOTTOM,
                            onClick = { showWhitelistDialog = true },
                            leadingIcon = { Icon(Icons.Rounded.Rule, contentDescription = null) }
                        )
                    }

                    // 3. Browsing Protection (HTTPS-Only, Block Pop-ups, Auto-Reject Cookie Banners)
                    VelunaraSettingsSection(
                        title = stringResource(R.string.pv_browsing_protection),
                        icon = Icons.Rounded.Https,
                        cardId = "privacy_https_only",
                        highlightIds = listOf("privacy_popups", "privacy_cookie_banners"),
                        targetHighlightId = targetHighlightItemId
                    ) {
                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.TOP,
                            title = stringResource(R.string.pv_https_only_mode),
                            subtitle = stringResource(R.string.pv_automatically_upgrade_connections_to_htt),
                            icon = Icons.Rounded.Https,
                            checked = httpsOnly,
                            onCheckedChange = onHttpsOnlyChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[1],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_block_pop_up_windows),
                            subtitle = stringResource(R.string.pv_prevents_unwanted_new_windows_and_intrus),
                            icon = Icons.Rounded.OpenInNew,
                            checked = blockPopups,
                            onCheckedChange = onBlockPopupsChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.BOTTOM,
                            title = stringResource(R.string.pv_auto_reject_cookie_banners_gdpr),
                            subtitle = stringResource(R.string.pv_automatically_declines_cookie_consent_po),
                            icon = Icons.Rounded.VerifiedUser,
                            checked = cookieBannerAutoReject,
                            onCheckedChange = onCookieBannerAutoRejectChange
                        )
                    }

                    // 4. Data, Lock & Passwords (Clear Data, Exit Purge, App Lock, Biometric Tab Lock, Password Manager)
                    VelunaraSettingsSection(
                        title = stringResource(R.string.pv_data_lock_passwords),
                        icon = Icons.Rounded.Lock,
                        cardId = "privacy_incognito",
                        highlightIds = listOf("privacy_clear_data", "privacy_app_lock", "privacy_passwords"),
                        targetHighlightId = targetHighlightItemId
                    ) {
                        com.velunara.browser.ui.containment.VelunaraGroupRow(
                            position = VelunaraGroupPosition.TOP,
                            title = stringResource(R.string.pv_clear_browsing_data),
                            subtitle = stringResource(R.string.pv_permanently_remove_history_cache_cookies),
                            icon = Icons.Rounded.DeleteOutline,
                            onClick = { showDeleteScreenDialog = true }
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_clear_data_on_exit),
                            subtitle = stringResource(R.string.pv_automatically_purge_cache_cookies_and_br),
                            icon = Icons.Rounded.DeleteSweep,
                            checked = clearOnExit,
                            onCheckedChange = onClearOnExitChange
                        )

                        VelunaraGroupNavigationRow(
                            variant = privacyRowVariants[1],
                            title = stringResource(R.string.pv_app_lock),
                            subtitle = stringResource(R.string.pv_fingerprint_or_passcode_protection_for_v),
                            position = VelunaraGroupPosition.MIDDLE,
                            onClick = onNavigateToAppLock,
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) }
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_biometric_tab_lock),
                            subtitle = stringResource(R.string.pv_require_biometric_authentication_fingerp),
                            icon = Icons.Rounded.Fingerprint,
                            checked = biometricTabLock,
                            onCheckedChange = onBiometricTabLockChange
                        )

                        VelunaraGroupNavigationRow(
                            variant = privacyRowVariants[0],
                            title = stringResource(R.string.pv_password_manager_autofill_vault),
                            subtitle = stringResource(R.string.pv_encrypted_local_credentials_passkeys_and),
                            position = VelunaraGroupPosition.BOTTOM,
                            onClick = { showPasswordsScreen = true },
                            leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null) }
                        )
                    }

                    // 5. Advanced (Collapsed by default; auto-expands on search target match)
                    VelunaraSettingsSection(
                        title = stringResource(R.string.pv_advanced),
                        icon = Icons.Rounded.Tune,
                        cardId = "privacy_advanced",
                        highlightIds = advancedHighlightIds,
                        targetHighlightId = targetHighlightItemId,
                        collapsible = true,
                        expanded = advancedExpanded,
                        onToggleExpand = { advancedExpanded = !advancedExpanded }
                    ) {
                        // Cross-site tracking Standard / Strict grouped control + underlying sp_ switches
                        VelunaraSectionLabel(stringResource(R.string.pv_cross_site_tracking))
                        val isCrossSiteStrict =
                            etpStrict && blockThirdPartyCookies && bounceTracking && totalCookieProtection && sessionPartitioning
                        val crossSiteModes = listOf(
                            Pair(
                                false,
                                Pair(
                                    stringResource(R.string.pv_standard),
                                    stringResource(R.string.pv_total_cookie_protection_and_session_part)
                                )
                            ),
                            Pair(
                                true,
                                Pair(
                                    stringResource(R.string.pv_strict),
                                    stringResource(R.string.pv_enables_strict_tracking_protection_third)
                                )
                            )
                        )
                        VelunaraGroup(rowCount = crossSiteModes.size) { index, position ->
                            val (strictMode, info) = crossSiteModes[index]
                            val (title, subtitle) = info
                            val isSelected = isCrossSiteStrict == strictMode
                            VelunaraGroupListRow(
                                position = position,
                                selected = isSelected,
                                onClick = { onCrossSiteTrackingChange(strictMode) },
                                leading = {
                                    VelunaraGroupIconBadge(
                                        icon = if (strictMode) Icons.Rounded.Security else Icons.Rounded.Shield,
                                        variant = if (isSelected) VelunaraBadgeVariant.PRIMARY else VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text(
                                        text = title,
                                        style = VelunaraText.rowTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = subtitle,
                                        style = VelunaraText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            )
                        }

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.TOP,
                            title = stringResource(R.string.pv_total_cookie_protection),
                            subtitle = stringResource(R.string.pv_dynamic_first_party_cookie_jar_isolation),
                            icon = Icons.Rounded.Cookie,
                            checked = totalCookieProtection,
                            onCheckedChange = onTotalCookieProtectionChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[1],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_unlinkable_session_partitioning),
                            subtitle = stringResource(R.string.pv_isolates_client_network_state_per_tab_se),
                            icon = Icons.Rounded.Splitscreen,
                            checked = sessionPartitioning,
                            onCheckedChange = onSessionPartitioningChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_block_third_party_cookies),
                            subtitle = stringResource(R.string.pv_prevent_cross_site_tracking_cookies_acro),
                            icon = Icons.Rounded.Block,
                            checked = blockThirdPartyCookies,
                            onCheckedChange = onBlockThirdPartyCookiesChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.BOTTOM,
                            title = stringResource(R.string.pv_bounce_tracking_protection),
                            subtitle = stringResource(R.string.pv_purges_redirect_tracker_state_when_trave),
                            icon = Icons.Rounded.AltRoute,
                            checked = bounceTracking,
                            onCheckedChange = onBounceTrackingChange
                        )

                        Spacer(Modifier.height(4.dp))

                        // Resist Fingerprinting with Canvas Letterboxing nested underneath
                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.TOP,
                            title = stringResource(R.string.pv_resist_fingerprinting_gecko_rfp),
                            subtitle = stringResource(R.string.pv_uniform_canvas_audio_context_hardware_me),
                            icon = Icons.Rounded.Fingerprint,
                            checked = fingerprintProtection,
                            onCheckedChange = onFingerprintProtectionChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[1],
                            position = VelunaraGroupPosition.BOTTOM,
                            modifier = Modifier.padding(start = 16.dp),
                            title = stringResource(R.string.pv_canvas_letterboxing),
                            subtitle = stringResource(R.string.pv_nested_under_resist_fingerprinting_adds_),
                            icon = Icons.Rounded.AspectRatio,
                            checked = canvasLetterboxing,
                            onCheckedChange = onCanvasLetterboxingChange
                        )

                        Spacer(Modifier.height(4.dp))

                        // Referrers, Signals, WebRTC, DRM, Autofill, JavaScript
                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.TOP,
                            title = stringResource(R.string.pv_strict_referrer_trimming),
                            subtitle = stringResource(R.string.pv_strips_cross_origin_url_paths_and_query_),
                            icon = Icons.Rounded.LinkOff,
                            checked = trimReferrers,
                            onCheckedChange = onTrimReferrersChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_privacy_signals_gpc_dnt),
                            subtitle = stringResource(R.string.pv_broadcasts_global_privacy_control_and_do),
                            icon = Icons.Rounded.Security,
                            checked = dntGpc,
                            onCheckedChange = onDntGpcChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[1],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_webrtc_ip_leak_protection),
                            subtitle = stringResource(R.string.pv_prevents_leaking_local_private_ip_addres),
                            icon = Icons.Rounded.WifiProtectedSetup,
                            checked = webrtcProtection,
                            onCheckedChange = onWebrtcProtectionChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_webgl_3d_graphics),
                            subtitle = stringResource(R.string.pv_allow_webgl_canvas_rendering_disabling_r),
                            icon = Icons.Rounded.Widgets,
                            checked = webglEnabled,
                            onCheckedChange = onWebglEnabledChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_passkeys_security_keys_webauthn),
                            subtitle = stringResource(R.string.pv_allow_websites_to_use_hardware_security_),
                            icon = Icons.Rounded.Key,
                            checked = webauthnEnabled,
                            onCheckedChange = onWebauthnEnabledChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_drm_content_playback),
                            subtitle = stringResource(R.string.pv_allow_playing_drm_protected_digital_medi),
                            icon = Icons.Rounded.PlayCircle,
                            checked = drmEnabled,
                            onCheckedChange = onDrmEnabledChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[0],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.pv_autofill_logins_passwords),
                            subtitle = stringResource(R.string.pv_automatically_suggest_and_fill_saved_cre),
                            icon = Icons.Rounded.Password,
                            checked = loginAutofillEnabled,
                            onCheckedChange = onLoginAutofillEnabledChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[1],
                            position = VelunaraGroupPosition.MIDDLE,
                            title = "JavaScript",
                            subtitle = stringResource(R.string.pv_enable_javascript_execution_for_web_page),
                            icon = Icons.Rounded.Code,
                            checked = javaScriptEnabled,
                            onCheckedChange = onJavaScriptEnabledChange
                        )

                        VelunaraSettingsToggleRow(
                            variant = privacyRowVariants[2],
                            position = VelunaraGroupPosition.BOTTOM,
                            title = stringResource(R.string.ui_shortcut_favicon_fetching),
                            subtitle = stringResource(R.string.ui_shortcut_favicon_fetching_desc),
                            icon = Icons.Rounded.Public,
                            checked = fetchShortcutFavicons,
                            onCheckedChange = onFetchShortcutFaviconsChange
                        )

                        Spacer(Modifier.height(4.dp))

                        // Secure Private DNS (DoH) inside Advanced
                        VelunaraSectionLabel(stringResource(R.string.pv_secure_private_dns_doh))
                        val dnsEntries = remember {
                            buildList<DnsEntry> {
                                add(DnsEntry.Single("OFF", "System Default (Off)", "Use default network DNS", false))
                                com.velunara.browser.unit.VelunaraDnsCatalog.presets.groupBy { it.provider }.forEach { (provider, list) ->
                                    if (list.size == 1) {
                                        add(DnsEntry.Single(list[0].mode, list[0].title, list[0].description, false))
                                    } else {
                                        add(DnsEntry.Group(provider, list.map { DnsChoice(it.mode, it.variant ?: it.provider, it.description) }))
                                    }
                                }
                                add(DnsEntry.Single("CUSTOM", "Custom DNS-over-HTTPS (DoH)", "Enter your preferred DoH resolver endpoint URL", true))
                            }
                        }
                        var expandedDns by rememberSaveable { mutableStateOf<String?>(null) }

                        VelunaraGroup(rowCount = dnsEntries.size) { index, position ->
                            when (val entry = dnsEntries[index]) {
                                is DnsEntry.Single -> {
                                    val isSelected = privateDnsMode == entry.mode
                                    VelunaraGroupListRow(
                                        position = position,
                                        selected = isSelected,
                                        onClick = {
                                            expandedDns = null
                                            onPrivateDnsModeChange(entry.mode)
                                        },
                                        leading = {
                                            VelunaraGroupIconBadge(
                                                icon = if (entry.custom) Icons.Rounded.Dns else Icons.Rounded.Security,
                                                variant = if (isSelected) VelunaraBadgeVariant.PRIMARY else VelunaraBadgeVariant.SURFACE_TONAL
                                            )
                                        },
                                        content = {
                                            Text(
                                                text = entry.title,
                                                style = VelunaraText.rowTitle,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = entry.desc,
                                                style = VelunaraText.rowSubtitle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        trailing = {
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    )
                                }
                                is DnsEntry.Group -> {
                                    val activeChoice = entry.choices.firstOrNull { it.mode == privateDnsMode }
                                    val isExpanded = expandedDns == entry.provider
                                    val chevronAngle by androidx.compose.animation.core.animateFloatAsState(
                                        targetValue = if (isExpanded) 180f else 0f,
                                        label = "dnsChevron"
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        VelunaraGroupListRow(
                                            position = position,
                                            selected = activeChoice != null,
                                            onClick = { expandedDns = if (isExpanded) null else entry.provider },
                                            leading = {
                                                VelunaraGroupIconBadge(
                                                    icon = Icons.Rounded.Security,
                                                    variant = if (activeChoice != null) VelunaraBadgeVariant.PRIMARY else VelunaraBadgeVariant.SURFACE_TONAL
                                                )
                                            },
                                            content = {
                                                Text(
                                                    text = entry.provider,
                                                    style = VelunaraText.rowTitle,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = activeChoice?.let { stringResource(R.string.privacy_using_label, it.label) } ?: stringResource(R.string.privacy_n_options, entry.choices.size),
                                                    style = VelunaraText.rowSubtitle,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            trailing = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (activeChoice != null) {
                                                        Icon(
                                                            Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                        Spacer(Modifier.width(6.dp))
                                                    }
                                                    Icon(
                                                        Icons.Rounded.ExpandMore,
                                                        contentDescription = if (isExpanded) stringResource(R.string.pv_collapse) else stringResource(R.string.pv_expand),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.rotate(chevronAngle)
                                                    )
                                                }
                                            }
                                        )
                                        AnimatedVisibility(visible = isExpanded, enter = androidx.compose.animation.fadeIn(VelunaraSpring.calm()) + androidx.compose.animation.expandIn(VelunaraSpring.calm()), exit = androidx.compose.animation.fadeOut(VelunaraSpring.calm()) + androidx.compose.animation.shrinkOut(VelunaraSpring.calm())) {
                                            Column(
                                                modifier = Modifier.padding(start = 20.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                entry.choices.forEachIndexed { i, choice ->
                                                    val chosen = privateDnsMode == choice.mode
                                                    VelunaraGroupListRow(
                                                        position = velunaraGroupPositionFor(i, entry.choices.size),
                                                        selected = chosen,
                                                        onClick = {
                                                            onPrivateDnsModeChange(choice.mode)
                                                            expandedDns = null
                                                        },
                                                        minHeight = 56.dp,
                                                        leading = {
                                                            VelunaraGroupIconBadge(
                                                                icon = Icons.Rounded.Dns,
                                                                variant = if (chosen) VelunaraBadgeVariant.PRIMARY else VelunaraBadgeVariant.SURFACE_TONAL,
                                                                size = 36.dp,
                                                                iconSize = 18.dp
                                                            )
                                                        },
                                                        content = {
                                                            Text(
                                                                text = choice.label,
                                                                style = VelunaraText.rowTitle,
                                                                color = MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = choice.desc,
                                                                style = VelunaraText.rowSubtitle,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        },
                                                        trailing = {
                                                            if (chosen) {
                                                                Icon(
                                                                    Icons.Rounded.CheckCircle,
                                                                    contentDescription = null,
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(22.dp)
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
                        }

                        if (privateDnsMode == "NEXTDNS") {
                            VelunaraHeroCard {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    TextField(
                                        value = nextDnsProfileId,
                                        onValueChange = onNextDnsProfileIdChange,
                                        label = { Text(stringResource(R.string.pv_nextdns_profile_id)) },
                                        placeholder = { Text("abc123") },
                                        supportingText = {
                                            Text(
                                                if (nextDnsProfileId.isBlank() ||
                                                    com.velunara.browser.unit.VelunaraDnsCatalog.isValidNextDnsProfileId(nextDnsProfileId)
                                                ) stringResource(R.string.pv_optional_uses_your_own_nextdns_profile_a)
                                                else stringResource(R.string.pv_profile_ids_are_4_12_letters_or_digits)
                                            )
                                        },
                                        isError = nextDnsProfileId.isNotBlank() &&
                                            !com.velunara.browser.unit.VelunaraDnsCatalog.isValidNextDnsProfileId(nextDnsProfileId),
                                        leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            unfocusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent
                                        ),
                                        modifier = Modifier.fillMaxWidth(), glass = false
                                    )
                                }
                            }
                        }

                        if (privateDnsMode == "CUSTOM") {
                            VelunaraHeroCard {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    TextField(
                                        value = customDohUrl,
                                        onValueChange = onCustomDohUrlChange,
                                        label = { Text(stringResource(R.string.ui_custom_doh_endpoint_url)) },
                                        placeholder = { Text("https://dns.adguard-dns.com/dns-query") },
                                        leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            unfocusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent
                                        ),
                                        modifier = Modifier.fillMaxWidth(), glass = false
                                    )
                                }
                            }
                        }
                    }

                    // 6. Reset Privacy to Recommended Action
                    VelunaraSettingsSection(
                        title = stringResource(R.string.pv_reset),
                        icon = Icons.Rounded.RestartAlt,
                        cardId = "privacy_reset",
                        targetHighlightId = targetHighlightItemId
                    ) {
                        com.velunara.browser.ui.containment.VelunaraGroupRow(
                            position = VelunaraGroupPosition.SINGLE,
                            icon = Icons.Rounded.RestartAlt,
                            title = stringResource(R.string.pv_reset_privacy_to_recommended),
                            subtitle = stringResource(R.string.pv_restore_default_hardened_profile_trackin),
                            onClick = { showResetPrivacyDialog = true }
                        )
                    }
                }
            }
        }

        if (showDeleteScreenDialog) {
            Box(modifier = Modifier.fillMaxSize()) {
                com.velunara.browser.compose.settings.VelunaraDeleteScreen(
                    onBackPress = { showDeleteScreenDialog = false }
                )
            }
        }
            }
        )
    }
}

// Same badge colour cycle the Settings hub and Account rows use.
private val privacyRowVariants = listOf(VelunaraBadgeVariant.PRIMARY, VelunaraBadgeVariant.SECONDARY, VelunaraBadgeVariant.TERTIARY)

private data class DnsChoice(val mode: String, val label: String, val desc: String)

private sealed interface DnsEntry {
    data class Single(val mode: String, val title: String, val desc: String, val custom: Boolean) : DnsEntry
    data class Group(val provider: String, val choices: List<DnsChoice>) : DnsEntry
}
