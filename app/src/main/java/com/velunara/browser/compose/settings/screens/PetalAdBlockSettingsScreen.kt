/*
 * VelunaraAdBlockSettingsScreen.kt
 * Recreated Material 3 Expressive Shields & Content Protection Center.
 * Designed for extreme simplicity, clarity, and rock-solid privacy:
 *   1. Master Shield Hero Card & 1-tap protection switch.
 *   2. Clear Protection Modes: Standard (Recommended) vs Aggressive.
 *   3. 4 Everyday Protection Toggles (Ads, Cookie Banners, Annoyances, URL Tracking).
 *   4. Clean Site Exceptions (Whitelisted Domains) management.
 *   5. Streamlined Advanced Tools (1-tap Filter Updates & Custom Rules).
 */

package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.components.VelunaraSpring

import android.content.Context
import androidx.compose.animation.*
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
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.velunara.browser.browser.VelunaraAdBlockEngine
import com.velunara.browser.browser.VelunaraAdBlockMode
import com.velunara.browser.browser.VelunaraFilterSubscriptionManager
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.IconSwitch
import com.velunara.browser.ui.components.scrollMotionBlur
import com.velunara.browser.ui.containment.*
import com.velunara.browser.ui.kit.Button
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VelunaraAdBlockSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }

    // Core States
    var activeMode by remember { mutableStateOf(VelunaraAdBlockEngine.getAdBlockMode(context)) }
    val isShieldEnabled = activeMode != VelunaraAdBlockMode.DISABLED

    var cookieDismissEnabled by remember {
        mutableStateOf(sp.getBoolean("sp_cookie_banner_auto_reject", sp.getBoolean("velunara_builtin_consent_manager", true)))
    }
    // Filter List & Advanced State (brave_social subscription is the single source of truth)
    var subscriptions by remember { mutableStateOf(VelunaraFilterSubscriptionManager.getSubscriptions(context)) }
    val blockAnnoyances = subscriptions.firstOrNull { it.id == "brave_social" }?.isEnabled ?: false
    var stripTrackingParams by remember {
        mutableStateOf(sp.getBoolean("sp_strip_tracking_parameters", true))
    }
    var isUpdatingLists by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var showAdvancedLists by remember { mutableStateOf(false) }

    // Whitelist State
    var showWhitelistDialog by remember { mutableStateOf(false) }
    var whitelistDomainInput by remember { mutableStateOf("") }
    var whitelistedDomains by remember { mutableStateOf(VelunaraAdBlockEngine.getWhitelistedDomains()) }

    // Custom Rules & Lists Dialogs
    var showCustomRulesDialog by remember { mutableStateOf(false) }
    var customRulesText by remember { mutableStateOf(VelunaraFilterSubscriptionManager.getCustomUserRules(context)) }
    var showAddCustomListDialog by remember { mutableStateOf(false) }
    var customListNameInput by remember { mutableStateOf("") }
    var customListUrlInput by remember { mutableStateOf("") }
    var customListError by remember { mutableStateOf<String?>(null) }

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val heroTitleColor = if (isGlass) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer
    val heroBodyColor = if (isGlass) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)


    // Dialog: Domain Whitelist

    if (showWhitelistDialog) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showWhitelistDialog = false },
            title = { Text("Allowed Websites") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Websites added here will completely bypass ad blocking and tracking shields.",
                        style = VelunaraText.dialogBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextField(
                            value = whitelistDomainInput,
                            onValueChange = { whitelistDomainInput = it },
                            placeholder = { Text("example.com") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = {
                                val domain = whitelistDomainInput.trim()
                                if (domain.isNotBlank()) {
                                    VelunaraAdBlockEngine.addDomainToWhitelist(context, domain)
                                    whitelistedDomains = VelunaraAdBlockEngine.getWhitelistedDomains()
                                    whitelistDomainInput = ""
                                }
                            }
                        ) {
                            Text("Add")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    if (whitelistedDomains.isEmpty()) {
                        Text(
                            "No websites currently whitelisted.",
                            style = VelunaraText.emptyState,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            whitelistedDomains.forEach { domain ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = domain,
                                        style = VelunaraText.listItemTitle,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = {
                                            VelunaraAdBlockEngine.removeDomainFromWhitelist(context, domain)
                                            whitelistedDomains = VelunaraAdBlockEngine.getWhitelistedDomains()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove website",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWhitelistDialog = false }) {
                    Text("Done")
                }
            }
        )
    }


    // Dialog: Custom User Rules

    if (showCustomRulesDialog) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showCustomRulesDialog = false },
            title = { Text("Custom Filter Rules") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Write or paste custom EasyList/uBlock rules (one per line, e.g. ||doubleclick.net^ or @@||example.com^).",
                        style = VelunaraText.dialogBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextField(
                        value = customRulesText,
                        onValueChange = { customRulesText = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        shape = RoundedCornerShape(12.dp),
                        placeholder = { Text("||example.com/ads/*\n@@||trusted-site.com^") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        VelunaraFilterSubscriptionManager.saveCustomUserRules(context, customRulesText)
                        showCustomRulesDialog = false
                    }
                ) {
                    Text("Save Rules")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRulesDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }


    // Dialog: Add Custom Filter Subscription URL

    if (showAddCustomListDialog) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = {
                showAddCustomListDialog = false
                customListError = null
            },
            title = { Text("Add Filter Subscription") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter the URL of an EasyList, uBlock, or hosts format filter list.",
                        style = VelunaraText.dialogBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    TextField(
                        value = customListNameInput,
                        onValueChange = { customListNameInput = it },
                        label = { Text("List Name") },
                        placeholder = { Text("My Custom List") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    TextField(
                        value = customListUrlInput,
                        onValueChange = {
                            customListUrlInput = it
                            customListError = null
                        },
                        label = { Text("List URL", maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                        placeholder = { Text("https://example.com/filters.txt") },
                        singleLine = true,
                        isError = customListError != null,
                        supportingText = customListError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val result = VelunaraFilterSubscriptionManager.addCustomSubscription(
                            context = context,
                            name = customListNameInput.trim(),
                            url = customListUrlInput.trim()
                        )
                        result.onSuccess {
                            subscriptions = VelunaraFilterSubscriptionManager.getSubscriptions(context)
                            showAddCustomListDialog = false
                            customListNameInput = ""
                            customListUrlInput = ""
                            customListError = null
                        }.onFailure {
                            customListError = it.message ?: "Invalid URL or duplicate subscription"
                        }
                    }
                ) {
                    Text("Add List")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomListDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }


    // Main UI Layout

    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "velunara_shields_center", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.screen_adblock_title),
                    subtitle = stringResource(R.string.screen_adblock_subtitle),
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
                // 1. Hero Shield Status Card
                val totalBlocked = VelunaraAdBlockEngine.getTotalBlockedCount()
                val blockedLabel = if (totalBlocked == 1L) "1 ad or tracker blocked" else "$totalBlocked ads & trackers blocked"

                VelunaraHeroCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isShieldEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isShieldEnabled) Icons.Rounded.Shield else Icons.Rounded.ShieldMoon,
                                    contentDescription = null,
                                    tint = if (isShieldEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isShieldEnabled) "Velunara Shield Active" else "Velunara Shield Disabled",
                                style = VelunaraText.cardTitle,
                                color = heroTitleColor
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isShieldEnabled) blockedLabel else "Browsing without ad or tracker defense",
                                style = VelunaraText.cardBody,
                                color = heroBodyColor
                            )
                        }
                    }
                }

                // 2. Master Shield Switch
                VelunaraSettingsToggleRow(
                    position = VelunaraGroupPosition.SINGLE,
                    title = "Shield Protection",
                    subtitle = "Blocks ads, trackers, banners, and intrusive network requests",
                    icon = Icons.Rounded.Security,
                    checked = isShieldEnabled,
                    onCheckedChange = { on ->
                        activeMode = if (on) VelunaraAdBlockMode.STANDARD else VelunaraAdBlockMode.DISABLED
                        VelunaraAdBlockEngine.setAdBlockMode(context, activeMode)
                    }
                )

                // 3. Protection Mode Selector (When Shield is Active)
                AnimatedVisibility(
                    visible = isShieldEnabled,
                    enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()),
                    exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
                ) {
                    VelunaraSettingsSection(
                        title = "Protection Level",
                        icon = Icons.Rounded.Tune
                    ) {
                        VelunaraGroupListRow(
                            position = VelunaraGroupPosition.TOP,
                            onClick = {
                                activeMode = VelunaraAdBlockMode.STANDARD
                                VelunaraAdBlockEngine.setAdBlockMode(context, activeMode)
                            },
                            leading = {
                                RadioButton(
                                    selected = activeMode == VelunaraAdBlockMode.STANDARD,
                                    onClick = {
                                        activeMode = VelunaraAdBlockMode.STANDARD
                                        VelunaraAdBlockEngine.setAdBlockMode(context, activeMode)
                                    }
                                )
                            },
                            content = {
                                Text(
                                    text = "Standard (Recommended)",
                                    style = VelunaraText.rowTitle
                                )
                                Text(
                                    text = "Blocks cross-site trackers, ads, and cookies while preserving first-party page features.",
                                    style = VelunaraText.rowSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )

                        VelunaraGroupListRow(
                            position = VelunaraGroupPosition.BOTTOM,
                            onClick = {
                                activeMode = VelunaraAdBlockMode.AGGRESSIVE
                                VelunaraAdBlockEngine.setAdBlockMode(context, activeMode)
                            },
                            leading = {
                                RadioButton(
                                    selected = activeMode == VelunaraAdBlockMode.AGGRESSIVE,
                                    onClick = {
                                        activeMode = VelunaraAdBlockMode.AGGRESSIVE
                                        VelunaraAdBlockEngine.setAdBlockMode(context, activeMode)
                                    }
                                )
                            },
                            content = {
                                Text(
                                    text = "Aggressive",
                                    style = VelunaraText.rowTitle
                                )
                                Text(
                                    text = "Strictly blocks all advertising scripts, first-party tracking, and telemetry pings.",
                                    style = VelunaraText.rowSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }

                // 4. Key Protection Toggles (Simple & Transparent)
                VelunaraSettingsSection(
                    title = "Protection Features",
                    icon = Icons.Rounded.CheckCircleOutline
                ) {
                    // Cookie & GDPR Popups
                    VelunaraSettingsToggleRow(
                        position = VelunaraGroupPosition.TOP,
                        title = "Auto-Dismiss Cookie Popups",
                        subtitle = "Automatically rejects non-essential tracking and closes GDPR consent modals",
                        icon = Icons.Rounded.Cookie,
                        checked = cookieDismissEnabled,
                        onCheckedChange = { on ->
                            cookieDismissEnabled = on
                            sp.edit()
                                .putBoolean("sp_cookie_banner_auto_reject", on)
                                .putBoolean("velunara_builtin_consent_manager", on)
                                .apply()
                            try {
                                com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
                            } catch (_: Throwable) {}
                        }
                    )

                    // Page Clutter & Annoyances
                    VelunaraSettingsToggleRow(
                        position = VelunaraGroupPosition.MIDDLE,
                        title = "Block Clutter & Annoyances",
                        subtitle = "Hides newsletter popups, floating chat widgets, and social media prompts",
                        icon = Icons.Rounded.NotificationsOff,
                        checked = blockAnnoyances,
                        onCheckedChange = { on ->
                            VelunaraFilterSubscriptionManager.toggleSubscription(context, "brave_social", on)
                            subscriptions = VelunaraFilterSubscriptionManager.getSubscriptions(context)
                            VelunaraFilterSubscriptionManager.reloadActiveRules(context)
                        }
                    )

                    // Strip URL Tracking
                    VelunaraSettingsToggleRow(
                        position = VelunaraGroupPosition.BOTTOM,
                        title = "Strip Tracking Parameters",
                        subtitle = "Removes tracking query tokens (utm_*, fbclid, gclid) from opened URLs",
                        icon = Icons.Rounded.LinkOff,
                        checked = stripTrackingParams,
                        onCheckedChange = { on ->
                            stripTrackingParams = on
                            sp.edit().putBoolean("sp_strip_tracking_parameters", on).apply()
                        }
                    )
                }

                // 5. Site Exceptions (Whitelist)
                VelunaraSettingsSection(
                    title = "Exceptions",
                    icon = Icons.Rounded.Rule
                ) {
                    VelunaraGroupNavigationRow(
                        title = "Allowed Websites (${whitelistedDomains.size})",
                        subtitle = if (whitelistedDomains.isEmpty()) "No websites currently bypass shields" else "Websites permitted to run ads and trackers",
                        position = VelunaraGroupPosition.SINGLE,
                        onClick = { showWhitelistDialog = true },
                        leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) }
                    )
                }

                // 6. Advanced Tools & Filter Lists (Cleanly Collapsed)
                VelunaraSettingsSection(
                    title = "Filter Management",
                    icon = Icons.Rounded.Layers
                ) {
                    val runUpdate: () -> Unit = {
                        if (!isUpdatingLists) {
                            isUpdatingLists = true
                            updateStatusMessage = "Checking for list updates..."
                            coroutineScope.launch {
                                val count = VelunaraFilterSubscriptionManager.updateAllSubscriptions(
                                    context = context,
                                    force = true,
                                    onProgress = { done, total, name ->
                                        updateStatusMessage = "Updating ($done/$total): $name"
                                    }
                                )
                                subscriptions = VelunaraFilterSubscriptionManager.getSubscriptions(context)
                                isUpdatingLists = false
                                updateStatusMessage = if (count > 0) "Updated $count filter lists" else "All filter lists up to date"
                            }
                        }
                    }

                    // 1-Tap Rule Updater Row
                    VelunaraGroupListRow(
                        position = VelunaraGroupPosition.TOP,
                        onClick = runUpdate,
                        leading = { VelunaraGroupIconBadge(Icons.Rounded.Sync) },
                        content = {
                            Text(
                                text = "Update Built-in Rules",
                                style = VelunaraText.rowTitle
                            )
                            val lastUpdate = VelunaraFilterSubscriptionManager.getLastUpdatedVersion(context)
                            val dateStr = if (lastUpdate > 0) {
                                SimpleDateFormat("MMM d, HH:mm", androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).format(Date(lastUpdate))
                            } else "Bundled"
                            Text(
                                text = updateStatusMessage ?: "EasyList, EasyPrivacy & uBlock · Last updated: $dateStr",
                                style = VelunaraText.rowSubtitle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailing = {
                            Button(
                                onClick = runUpdate,
                                enabled = !isUpdatingLists,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                if (isUpdatingLists) {
                                    com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 18.dp)
                                } else {
                                    Text("Update")
                                }
                            }
                        }
                    )

                    // Custom User Rules Row
                    VelunaraGroupNavigationRow(
                        title = "Custom User Rules",
                        subtitle = "Add custom URL blocking or exception rules",
                        position = VelunaraGroupPosition.MIDDLE,
                        onClick = { showCustomRulesDialog = true },
                        leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) }
                    )

                    // Expand / Collapse Full Filter Subscriptions
                    VelunaraGroupListRow(
                        position = VelunaraGroupPosition.BOTTOM,
                        onClick = { showAdvancedLists = !showAdvancedLists },
                        leading = {
                            VelunaraGroupIconBadge(if (showAdvancedLists) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore)
                        },
                        content = {
                            Text(
                                text = if (showAdvancedLists) "Hide Detailed Filter Lists" else "Show All Filter Lists (${subscriptions.size})",
                                style = VelunaraText.rowTitle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                }

                // Expanded Detailed Subscriptions (Only visible when user toggles it open)
                AnimatedVisibility(
                    visible = showAdvancedLists,
                    enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()),
                    exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        subscriptions.forEachIndexed { index, sub ->
                            val toggle: (Boolean) -> Unit = { enabled ->
                                VelunaraFilterSubscriptionManager.toggleSubscription(context, sub.id, enabled)
                                subscriptions = VelunaraFilterSubscriptionManager.getSubscriptions(context)
                                if (sub.id == "brave_social") {
                                    VelunaraFilterSubscriptionManager.reloadActiveRules(context)
                                }
                            }
                            VelunaraGroupListRow(
                                position = velunaraGroupPositionFor(index, subscriptions.size + 1),
                                onClick = { toggle(!sub.isEnabled) },
                                leading = {
                                    VelunaraGroupIconBadge(
                                        icon = Icons.Rounded.FilterList,
                                        variant = if (sub.isCustom) VelunaraBadgeVariant.TERTIARY else VelunaraBadgeVariant.PRIMARY
                                    )
                                },
                                content = {
                                    Text(
                                        text = sub.name,
                                        style = VelunaraText.rowTitle,
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sub.description,
                                        style = VelunaraText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    IconSwitch(
                                        checked = sub.isEnabled,
                                        icon = Icons.Rounded.Check,
                                        onCheckedChange = toggle
                                    )
                                }
                            )
                        }

                        // Add Custom Subscription URL Button
                        VelunaraGroupListRow(
                            position = VelunaraGroupPosition.SINGLE,
                            onClick = { showAddCustomListDialog = true },
                            leading = { VelunaraGroupIconBadge(Icons.Rounded.AddCircleOutline) },
                            content = {
                                Text(
                                    text = "Add Custom Filter Subscription URL",
                                    style = VelunaraText.rowTitle,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.navigationBarsPadding().height(16.dp))
            }
        }
    }
}
