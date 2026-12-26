package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.FilledTonalButton
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.browser.AlbumController
import com.velunara.browser.browser.VelunaraTabViewController
import com.velunara.browser.ui.glass.captureGlassWallpaper
import com.velunara.browser.ui.components.IconSwitch
import com.velunara.browser.ui.containment.VelunaraFilterChip
import com.velunara.browser.ui.containment.VelunaraSuggestionChip
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import com.velunara.browser.ui.containment.velunaraSheetSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraSiteInfoBottomSheet(
    albumController: AlbumController?,
    onDismissRequest: () -> Unit,
    onResetSiteData: () -> Unit
) {
    val context = LocalContext.current
    val mainAct = context as? com.velunara.browser.activity.MainActivity
    val currentTab = mainAct?.viewModel?.activeTab?.collectAsStateWithLifecycle()?.value
    val tabViewController = albumController as? VelunaraTabViewController
    
    val currentUrl = currentTab?.content?.url?.takeIf { it.isNotBlank() } ?: albumController?.url ?: ""
    val domain = remember(currentUrl) { VelunaraAndroidUtils.domain(currentUrl) }
    val favicon: Bitmap? = currentTab?.content?.icon ?: tabViewController?.favicon

    // Check GeckoView SecurityInformation if available, plus URL scheme
    val isSecureConnection = (currentTab?.content?.securityInfo?.isSecure == true) || (tabViewController?.currentSecurityInfo?.isSecure == true)
    val securityHost = tabViewController?.currentSecurityInfo?.host ?: domain.takeIf { it.isNotBlank() }
    val effectiveUrl = remember(currentUrl) {
        val trimmed = currentUrl.trim()
        if (trimmed.isEmpty()) ""
        else if (trimmed.contains("://")) trimmed
        else "https://$trimmed"
    }
    val urlScheme = remember(effectiveUrl) {
        try {
            val uri = Uri.parse(effectiveUrl)
            uri.scheme?.lowercase() ?: ""
        } catch (_: Exception) {
            ""
        }
    }
    val isHttps = urlScheme == "https" || isSecureConnection
    val isHttp = urlScheme == "http"
    val isInternalPage = currentUrl.startsWith("velunara:") || currentUrl.startsWith("about:")
    val isPrivate = (currentTab?.content?.private == true) || (tabViewController?.isIncognito == true)

    // Cookie Count for domain
    var cookieCount by remember(currentUrl) {
        mutableIntStateOf(
            try {
                com.velunara.browser.download.VelunaraGeckoCookieBridge.getCookieCount(currentUrl)
            } catch (e: Exception) { 0 }
        )
    }

    // Real Gecko site permission states backed by VelunaraSitePermissionsBridge
    val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var isCameraAllowed by remember(currentUrl, isPrivate) { mutableStateOf(false) }
    var isMicAllowed by remember(currentUrl, isPrivate) { mutableStateOf(false) }
    var isLocationAllowed by remember(currentUrl, isPrivate) { mutableStateOf(false) }
    var isNotificationsAllowed by remember(currentUrl, isPrivate) { mutableStateOf(false) }

    LaunchedEffect(currentUrl, isPrivate) {
        val statuses = com.velunara.browser.engine.gecko.VelunaraSitePermissionsBridge.getOriginPermissionStatuses(
            context = context,
            url = currentUrl,
            isPrivate = isPrivate
        )
        isCameraAllowed = statuses[mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.CAMERA] ==
            mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
        isMicAllowed = statuses[mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.MICROPHONE] ==
            mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
        isLocationAllowed = statuses[mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.LOCATION] ==
            mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
        isNotificationsAllowed = statuses[mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.NOTIFICATION] ==
            mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
    }

    // Site display preferences
    var isDesktopSite by remember(domain) {
        mutableStateOf(
            if (domain.isNotEmpty() && sp.contains("sp_desktop_site_$domain")) {
                sp.getBoolean("sp_desktop_site_$domain", false)
            } else {
                sp.getBoolean("sp_desktop_site", false)
            }
        )
    }

    // Enhanced Tracking Protection (ETP) breakdown
    val isDomainWhitelisted = remember(domain) { com.velunara.browser.browser.VelunaraAdBlockEngine.isDomainWhitelisted(domain) }
    var trackingProtectionEnabled by remember(domain, isDomainWhitelisted) { mutableStateOf(!isDomainWhitelisted) }
    val blockedCount = remember(domain) { com.velunara.browser.browser.VelunaraAdBlockEngine.getBlockedCountForDomain(domain) }
    val categoryCounts = remember(domain) { com.velunara.browser.browser.VelunaraAdBlockEngine.getCategoryCountsForDomain(domain) }

    val isLiquidGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")

    com.velunara.browser.ui.containment.VelunaraSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            // --- Domain & Security Header (PixelMusic sheet style, live-glass aware) ---
            com.velunara.browser.ui.containment.VelunaraSheetHeader(
                title = domain.ifEmpty { "Current Website" },
                subtitle = when {
                    isHttps -> "Connection is secure"
                    isInternalPage -> "Internal browser page"
                    isHttp -> "Connection not secure"
                    else -> "Connection status unavailable"
                },
                leading = {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .velunaraSheetSurface(
                                com.velunara.browser.ui.theme.SmoothRoundedShape(24.dp),
                                MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (favicon != null) {
                            Image(
                                bitmap = favicon.asImageBitmap(),
                                contentDescription = stringResource(R.string.ui_site_favicon),
                                modifier = Modifier.size(40.dp).clip(ExpressiveButtonShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            val certDetails = when {
                securityHost != null && isHttps ->
                    "Host: $securityHost\nYour connection is encrypted and verified."
                isHttps -> "Your information is encrypted when sent to this site."
                isInternalPage -> "This page is part of Velunara Browser and does not send network data."
                isHttp -> "You should not enter sensitive info on this site (unencrypted HTTP)."
                else -> "Security information is unavailable for this page."
            }
            com.velunara.browser.ui.containment.VelunaraSheetListRow(
                title = when {
                    isHttps -> "Encrypted Connection"
                    isInternalPage -> "Secure Local Origin"
                    isHttp -> "Unencrypted Connection"
                    else -> "Connection status unavailable"
                },
                subtitle = certDetails,
                icon = when {
                    isHttps || isInternalPage -> Icons.Rounded.Lock
                    isHttp -> Icons.Rounded.LockOpen
                    else -> Icons.Rounded.HelpOutline
                },
                tone = when {
                    isHttps || isInternalPage -> com.velunara.browser.ui.containment.VelunaraSheetTone.Primary
                    isHttp -> com.velunara.browser.ui.containment.VelunaraSheetTone.Danger
                    else -> com.velunara.browser.ui.containment.VelunaraSheetTone.Secondary
                },
                onClick = {}
            )

            Spacer(modifier = Modifier.height(14.dp))

            // --- Enhanced Tracking Protection (ETP Shield) Section ---
            Text(
                text = stringResource(R.string.ui_enhanced_tracking_protection),
                style = VelunaraText.sectionHeader,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
            )

            com.velunara.browser.ui.containment.VelunaraHeroCard(
                shape = com.velunara.browser.ui.containment.VelunaraContainmentShapes.Hero,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (trackingProtectionEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (trackingProtectionEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 50.dp,
                            iconSize = 24.dp
                        ) {
                            Icon(
                                imageVector = if (trackingProtectionEnabled) Icons.Rounded.Shield else Icons.Rounded.ShieldMoon,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (trackingProtectionEnabled) "Protections Active" else "Protections Paused",
                                style = VelunaraText.cardTitle
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (trackingProtectionEnabled) {
                                    if (blockedCount > 0) "$blockedCount trackers & ads blocked on this site" else "Blocking known cross-site trackers & ads"
                                } else {
                                    "Protection is disabled for this domain"
                                },
                                style = VelunaraText.cardBody,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        IconSwitch(
                            checked = trackingProtectionEnabled,
                            icon = Icons.Rounded.Check,
                            onCheckedChange = { enabled ->
                                trackingProtectionEnabled = enabled
                                if (enabled) {
                                    com.velunara.browser.browser.VelunaraAdBlockEngine.removeDomainFromWhitelist(context, domain)
                                } else {
                                    com.velunara.browser.browser.VelunaraAdBlockEngine.addDomainToWhitelist(context, domain)
                                }
                                tabViewController?.reload()
                            }
                        )
                    }

                    if (trackingProtectionEnabled) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val adsLabel = if (categoryCounts.ads > 0) "Ads: ${categoryCounts.ads}" else "Ads: 0"
                            val trackersLabel = if (categoryCounts.analytics > 0) "Trackers: ${categoryCounts.analytics}" else "Trackers: 0"
                            val socialLabel = if (categoryCounts.social > 0) "Social: ${categoryCounts.social}" else "Social: 0"
                            val cookiesLabel = if (categoryCounts.cookies > 0) "Cookies: ${categoryCounts.cookies}" else "Cookies: Isolated"

                            VelunaraSuggestionChip(
                                onClick = {},
                                label = { Text(adsLabel, style = VelunaraText.badge, maxLines = 1) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            VelunaraSuggestionChip(
                                onClick = {},
                                label = { Text(trackersLabel, style = VelunaraText.badge, maxLines = 1) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            VelunaraSuggestionChip(
                                onClick = {},
                                label = { Text(socialLabel, style = VelunaraText.badge, maxLines = 1) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            VelunaraSuggestionChip(
                                onClick = {},
                                label = { Text(cookiesLabel, style = VelunaraText.badge, maxLines = 1) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        var isForgetful by remember {
                            mutableStateOf(com.velunara.browser.privacy.ForgetfulBrowsingManager.isDomainForgetful(context, domain))
                        }
                        com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP,
                            title = "Forgetful Browsing",
                            subtitle = "Clear cookies, storage and cache when tab is closed",
                            icon = Icons.Rounded.DeleteSweep,
                            checked = isForgetful,
                            onCheckedChange = { checked ->
                                isForgetful = checked
                                com.velunara.browser.privacy.ForgetfulBrowsingManager.setDomainForgetful(context, domain, checked)
                            }
                        )
                        var isDarkWhitelisted by remember {
                            mutableStateOf(
                                com.velunara.browser.extensions.VelunaraBuiltInExtensionManager.isDomainInWhitelist(
                                    domain,
                                    com.velunara.browser.extensions.VelunaraBuiltInExtensionManager.getDarkWebpagesWhitelist(context)
                                )
                            )
                        }
                        com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM,
                            title = "Smart Dark Mode for Site",
                            subtitle = if (!isDarkWhitelisted) "Active (bright canvas inverted if not dark)" else "Excluded from Smart Dark Mode",
                            icon = Icons.Rounded.Nightlight,
                            checked = !isDarkWhitelisted,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    com.velunara.browser.extensions.VelunaraBuiltInExtensionManager.removeDarkWebpageWhitelist(context, domain)
                                    isDarkWhitelisted = false
                                } else {
                                    com.velunara.browser.extensions.VelunaraBuiltInExtensionManager.addDarkWebpageWhitelist(context, domain)
                                    isDarkWhitelisted = true
                                }
                                tabViewController?.reload()
                            }
                        )

                        // Dark mode for this site: follow global / force dark / force light.
                        // Stored as sp_force_dark_$domain; the global sp_force_dark_mode is never touched.
                        if (domain.isNotEmpty()) {
                            var siteScheme by remember(domain) {
                                mutableStateOf(com.velunara.browser.engine.gecko.VelunaraSiteColorScheme.get(sp, domain))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Dark mode for this site",
                                style = VelunaraText.sectionHeader,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            val schemeValues = listOf(
                                com.velunara.browser.engine.gecko.VelunaraSiteColorScheme.FOLLOW,
                                com.velunara.browser.engine.gecko.VelunaraSiteColorScheme.DARK,
                                com.velunara.browser.engine.gecko.VelunaraSiteColorScheme.LIGHT
                            )
                            com.velunara.browser.ui.containment.VelunaraSheetSegmentedBar(
                                segments = listOf(
                                    com.velunara.browser.ui.containment.VelunaraSheetSegment("Follow", Icons.Rounded.BrightnessAuto),
                                    com.velunara.browser.ui.containment.VelunaraSheetSegment("Dark", Icons.Rounded.DarkMode),
                                    com.velunara.browser.ui.containment.VelunaraSheetSegment("Light", Icons.Rounded.LightMode)
                                ),
                                selectedIndex = schemeValues.indexOf(siteScheme).coerceAtLeast(0),
                                onSelect = { index ->
                                    val next = schemeValues[index]
                                    if (next != siteScheme) {
                                        siteScheme = next
                                        com.velunara.browser.engine.gecko.VelunaraSiteColorScheme.set(sp, domain, next)
                                        // Re-applies the override for this tab and reloads the page.
                                        if (tabViewController != null) {
                                            tabViewController.onSiteColorSchemeChanged()
                                        } else if (mainAct != null) {
                                            mainAct.viewModel.activeTab.value?.id?.let { activeId ->
                                                com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.setSiteColorScheme(
                                                    activeId,
                                                    com.velunara.browser.engine.gecko.VelunaraSiteColorScheme.toGecko(next),
                                                    sp
                                                )
                                            }
                                            mainAct.viewModel.reload()
                                        }
                                    }
                                }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        com.velunara.browser.ui.containment.VelunaraSheetPill(
                            text = "Zap Element",
                            icon = Icons.Rounded.Bolt,
                            tone = com.velunara.browser.ui.containment.VelunaraSheetTone.Tertiary,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onDismissRequest()
                                com.velunara.browser.privacy.VelunaraElementZapper.launch(mainAct, albumController)
                            }
                        )

                        Spacer(Modifier.height(6.dp))
                        var showBlockElementDialog by remember { mutableStateOf(false) }
                        var customCssSelector by remember { mutableStateOf("") }
                        com.velunara.browser.ui.containment.VelunaraSheetPill(
                            text = "Block Page Element",
                            icon = Icons.Rounded.Block,
                            tone = com.velunara.browser.ui.containment.VelunaraSheetTone.Secondary,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { showBlockElementDialog = true }
                        )

                        if (showBlockElementDialog) {
                            com.velunara.browser.ui.containment.VelunaraAlertDialog(
                                onDismissRequest = { showBlockElementDialog = false },
                                title = "Block Element on $domain",
                                message = "Enter a CSS selector (e.g. '.newsletter-modal', '#paywall-banner') to permanently hide it from this domain.",
                                confirmText = "Block",
                                onConfirm = {
                                    if (customCssSelector.isNotBlank()) {
                                        com.velunara.browser.privacy.VelunaraElementBlocker.addSelector(context, domain, customCssSelector.trim())
                                        tabViewController?.reload()
                                        showBlockElementDialog = false
                                    }
                                },
                                dismissText = "Cancel",
                                onDismiss = { showBlockElementDialog = false },
                                confirmEnabled = customCssSelector.isNotBlank(),
                                content = {
                                    TextField(
                                        value = customCssSelector,
                                        onValueChange = { customCssSelector = it },
                                        placeholder = { Text("e.g. .popup-overlay") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = TextFieldDefaults.colors(
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // --- Cookies & Site Data Section ---
            Text(
                text = stringResource(R.string.ui_cookies_site_data),
                style = VelunaraText.sectionHeader,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
            )

            com.velunara.browser.ui.containment.VelunaraHeroCard(
                shape = com.velunara.browser.ui.containment.VelunaraContainmentShapes.Hero,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cookie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ui_stored_cookies_cache),
                            style = VelunaraText.cardTitle
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (cookieCount > 0) "$cookieCount active cookies" else "No active cookies stored",
                            style = VelunaraText.cardBody
                        )
                    }

                    var siteResetExpanded by remember { mutableStateOf(false) }
                    Box {
                        ExpressiveSplitButton(
                            label = stringResource(R.string.ui_reset),
                            onPrimaryClick = {
                                try {
                                    com.velunara.browser.unit.VelunaraCacheManager.clearSiteData(context, domain, includeCookies = true, includePermissions = false)
                                    cookieCount = 0
                                    onResetSiteData()
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            },
                            onMenuClick = { siteResetExpanded = !siteResetExpanded },
                            icon = Icons.Rounded.DeleteSweep,
                            isMenuExpanded = siteResetExpanded,
                            variant = SplitButtonVariant.TONAL,
                            height = 38.dp
                        )

                        com.velunara.browser.ui.containment.VelunaraPopupMenu(
                            expanded = siteResetExpanded,
                            onDismissRequest = { siteResetExpanded = false },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = { Text(stringResource(R.string.ui_clear_cookies_only)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Cookie, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    siteResetExpanded = false
                                    try {
                                        com.velunara.browser.unit.VelunaraCacheManager.clearSiteData(context, domain, includeCookies = true, includePermissions = false)
                                        cookieCount = 0
                                    } catch (_: Exception) {}
                                }
                            )
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = { Text(stringResource(R.string.ui_reset_site_permissions)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    siteResetExpanded = false
                                    try {
                                        com.velunara.browser.unit.VelunaraCacheManager.clearSiteData(context, domain, includeCookies = false, includePermissions = true)
                                        com.velunara.browser.engine.gecko.VelunaraSitePermissionsBridge.clearOriginPermissions(
                                            context = context,
                                            url = currentUrl,
                                            isPrivate = isPrivate
                                        )
                                        isCameraAllowed = false
                                        isMicAllowed = false
                                        isLocationAllowed = false
                                        isNotificationsAllowed = false
                                        isDesktopSite = sp.getBoolean("sp_desktop_site", false)
                                        tabViewController?.reload()
                                    } catch (_: Exception) {}
                                }
                            )
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = { Text(stringResource(R.string.ui_clear_storage_cache)) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    siteResetExpanded = false
                                    try {
                                        com.velunara.browser.unit.VelunaraCacheManager.clearSiteCache(context, domain)
                                        onResetSiteData()
                                    } catch (_: Exception) {}
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // --- Site Permissions Section ---
            Text(
                text = stringResource(R.string.ui_page_permissions),
                style = VelunaraText.sectionHeader,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // Camera
                com.velunara.browser.ui.containment.VelunaraGroupToggleRow(
                    title = stringResource(R.string.ui_camera_access),
                    subtitle = if (isCameraAllowed) "Allowed" else "Blocked",
                    checked = isCameraAllowed,
                    position = com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP,
                    onCheckedChange = { allowed ->
                        isCameraAllowed = allowed
                        com.velunara.browser.engine.gecko.VelunaraSitePermissionsBridge.setOriginPermission(
                            context = context,
                            url = currentUrl,
                            isPrivate = isPrivate,
                            permission = mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.CAMERA,
                            status = if (allowed) mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
                            else mozilla.components.concept.engine.permission.SitePermissions.Status.BLOCKED
                        )
                        if (allowed && context is android.app.Activity) {
                            VelunaraAndroidUtils.grantPermissionsCamera(context)
                        }
                        tabViewController?.reload()
                    },
                    leadingIcon = {
                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isCameraAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isCameraAllowed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 38.dp,
                            iconSize = 18.dp
                        ) {
                            Icon(imageVector = Icons.Rounded.Videocam, contentDescription = null)
                        }
                    }
                )

                // Microphone
                com.velunara.browser.ui.containment.VelunaraGroupToggleRow(
                    title = stringResource(R.string.ui_microphone_access),
                    subtitle = if (isMicAllowed) "Allowed" else "Blocked",
                    checked = isMicAllowed,
                    position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                    onCheckedChange = { allowed ->
                        isMicAllowed = allowed
                        com.velunara.browser.engine.gecko.VelunaraSitePermissionsBridge.setOriginPermission(
                            context = context,
                            url = currentUrl,
                            isPrivate = isPrivate,
                            permission = mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.MICROPHONE,
                            status = if (allowed) mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
                            else mozilla.components.concept.engine.permission.SitePermissions.Status.BLOCKED
                        )
                        if (allowed && context is android.app.Activity) {
                            VelunaraAndroidUtils.grantPermissionsMic(context)
                        }
                        tabViewController?.reload()
                    },
                    leadingIcon = {
                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isMicAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isMicAllowed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 38.dp,
                            iconSize = 18.dp
                        ) {
                            Icon(imageVector = Icons.Rounded.Mic, contentDescription = null)
                        }
                    }
                )

                // Location
                com.velunara.browser.ui.containment.VelunaraGroupToggleRow(
                    title = stringResource(R.string.ui_location_access),
                    subtitle = if (isLocationAllowed) "Allowed" else "Blocked",
                    checked = isLocationAllowed,
                    position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                    onCheckedChange = { allowed ->
                        isLocationAllowed = allowed
                        com.velunara.browser.engine.gecko.VelunaraSitePermissionsBridge.setOriginPermission(
                            context = context,
                            url = currentUrl,
                            isPrivate = isPrivate,
                            permission = mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.LOCATION,
                            status = if (allowed) mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
                            else mozilla.components.concept.engine.permission.SitePermissions.Status.BLOCKED
                        )
                        if (allowed && context is android.app.Activity) {
                            VelunaraAndroidUtils.grantPermissionsLoc(context)
                        } else if (!allowed) {
                            try {
                                com.velunara.browser.unit.VelunaraCacheManager.clearSiteData(context, domain, includeCookies = false, includePermissions = true)
                            } catch (ignored: Exception) {}
                        }
                        tabViewController?.reload()
                    },
                    leadingIcon = {
                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isLocationAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isLocationAllowed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 38.dp,
                            iconSize = 18.dp
                        ) {
                            Icon(imageVector = Icons.Rounded.MyLocation, contentDescription = null)
                        }
                    }
                )

                // Notifications
                com.velunara.browser.ui.containment.VelunaraGroupToggleRow(
                    title = stringResource(R.string.ui_notifications),
                    subtitle = if (isNotificationsAllowed) "Allowed" else "Blocked",
                    checked = isNotificationsAllowed,
                    position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                    onCheckedChange = { allowed ->
                        isNotificationsAllowed = allowed
                        com.velunara.browser.engine.gecko.VelunaraSitePermissionsBridge.setOriginPermission(
                            context = context,
                            url = currentUrl,
                            isPrivate = isPrivate,
                            permission = mozilla.components.concept.engine.permission.SitePermissionsStorage.Permission.NOTIFICATION,
                            status = if (allowed) mozilla.components.concept.engine.permission.SitePermissions.Status.ALLOWED
                            else mozilla.components.concept.engine.permission.SitePermissions.Status.BLOCKED
                        )
                        if (allowed && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && context is android.app.Activity) {
                            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                androidx.core.app.ActivityCompat.requestPermissions(context, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
                            }
                        }
                        tabViewController?.reload()
                    },
                    leadingIcon = {
                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isNotificationsAllowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isNotificationsAllowed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 38.dp,
                            iconSize = 18.dp
                        ) {
                            Icon(imageVector = Icons.Rounded.Notifications, contentDescription = null)
                        }
                    }
                )

                // Desktop Site (Per-site override)
                com.velunara.browser.ui.containment.VelunaraGroupToggleRow(
                    title = stringResource(R.string.ui_desktop_site_2),
                    subtitle = if (isDesktopSite) "Requesting desktop version" else "Mobile version",
                    checked = isDesktopSite,
                    position = com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM,
                    onCheckedChange = { allowed ->
                        isDesktopSite = allowed
                        if (domain.isNotEmpty()) {
                            sp.edit().putBoolean("sp_desktop_site_$domain", allowed).apply()
                        }
                        tabViewController?.setDesktopMode(allowed)
                    },
                    leadingIcon = {
                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isDesktopSite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isDesktopSite) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            size = 38.dp,
                            iconSize = 18.dp
                        ) {
                            Icon(imageVector = Icons.Rounded.DesktopWindows, contentDescription = null)
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
