package com.velunara.browser.account

import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.velunara.browser.account.progress.VelunaraProgressStore
import com.velunara.browser.account.progress.VelunaraXp
import com.velunara.browser.account.sync.VelunaraFolderSync
import com.velunara.browser.account.sync.SyncDevice
import com.velunara.browser.predictive.VelunaraPredictiveBackSurface
import com.velunara.browser.predictive.VelunaraScreenWrapper
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.bouncyClickable
import com.velunara.browser.ui.containment.VelunaraBadgeVariant
import com.velunara.browser.ui.containment.VelunaraGroupControlRow
import com.velunara.browser.ui.containment.VelunaraGroupNavigationRow
import com.velunara.browser.ui.containment.VelunaraHeroCard
import com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog
import com.velunara.browser.ui.containment.VelunaraSectionLabel
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.containment.velunaraConnectedShape
import com.velunara.browser.ui.containment.velunaraGroupPositionFor
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The one account page: local profile and personalisation, sync through a folder the user owns,
 * security, and data. It is built from the shared expressive containment components, so Material 3
 * Expressive shapes always apply and Liquid Glass applies whenever the user has it toggled on.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraAccountScreen(
    backgroundSnapshot: androidx.compose.ui.graphics.ImageBitmap? = null,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    // False when hosted inside Settings, whose container owns the single predictive-back surface.
    wrapPredictive: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    fun say(msg: String) { scope.launch { snackbar.showSnackbar(msg) } }

    // identity and sync state
    val profile = VelunaraUserProfileManager.currentProfile
    val configured by VelunaraFolderSync.configured.collectAsStateWithLifecycle()
    val folderName by VelunaraFolderSync.folderName.collectAsStateWithLifecycle()
    val syncing by VelunaraFolderSync.syncing.collectAsStateWithLifecycle()
    val lastSync by VelunaraFolderSync.lastSync.collectAsStateWithLifecycle()
    val syncError by VelunaraFolderSync.error.collectAsStateWithLifecycle()
    val syncMessage by VelunaraFolderSync.message.collectAsStateWithLifecycle()
    val otherDevices by VelunaraFolderSync.devices.collectAsStateWithLifecycle()
    val receivedTabs by VelunaraFolderSync.receivedTabs.collectAsStateWithLifecycle()
    val account = remember(profile, configured, folderName) {
        VelunaraAccountRepository.resolve(profile, configured, folderName)
    }

    LaunchedEffect(Unit) {
        VelunaraUserProfileManager.init(context)
        VelunaraProgressStore.init(context)
        VelunaraFolderSync.init(context)
    }
    LaunchedEffect(syncError) { syncError?.let { snackbar.showSnackbar(it); VelunaraFolderSync.clearError() } }

    // sync preferences
    var bookmarksOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_BOOKMARKS)) }
    var historyOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_HISTORY)) }
    var shortcutsOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_SHORTCUTS)) }
    var rulesOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_RULES)) }
    var tabsOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_TABS)) }
    var passwordsOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_PASSWORDS)) }
    var deviceName by remember { mutableStateOf(VelunaraFolderSync.deviceName(context)) }
    var autoOn by remember { mutableStateOf(VelunaraFolderSync.isOn(context, VelunaraFolderSync.KEY_AUTO)) }
    var syncExpanded by remember { mutableStateOf(false) }

    // security prefs (live)
    var appLockOn by remember { mutableStateOf(sp.getBoolean("sp_app_lock_enabled", false)) }
    var appLockType by remember { mutableStateOf(sp.getString("sp_app_lock_type", "FINGERPRINT") ?: "FINGERPRINT") }
    var clearOnExit by remember { mutableStateOf(sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)) }
    var httpsOnly by remember { mutableStateOf(sp.getBoolean("sp_https_only", false)) }
    DisposableEffect(sp) {
        val l = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                null, "sp_app_lock_enabled" -> appLockOn = sp.getBoolean("sp_app_lock_enabled", false)
                "sp_app_lock_type" -> appLockType = sp.getString("sp_app_lock_type", "FINGERPRINT") ?: "FINGERPRINT"
                "sp_https_only", "profileStandard_httpsOnly" ->
                    httpsOnly = sp.getBoolean("sp_https_only", sp.getBoolean("profileStandard_httpsOnly", false))
                "sp_clear_quit", "sp_clear_on_exit" ->
                    clearOnExit = sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)
            }
            if (key == null) {
                appLockType = sp.getString("sp_app_lock_type", "FINGERPRINT") ?: "FINGERPRINT"
                httpsOnly = sp.getBoolean("sp_https_only", sp.getBoolean("profileStandard_httpsOnly", false))
                clearOnExit = sp.getBoolean("sp_clear_quit", false) || sp.getBoolean("sp_clear_on_exit", false)
            }
        }
        sp.registerOnSharedPreferenceChangeListener(l)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(l) }
    }

    // ui state
    var showNameDialog by remember { mutableStateOf(false) }
    var showBioDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var showSetup by remember { mutableStateOf(false) }
    var showPassphrase by remember { mutableStateOf(false) }
    var showResetSync by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }
    var showReset by remember { mutableStateOf(false) }
    var showClearData by remember { mutableStateOf(false) }
    var showRewards by remember { mutableStateOf(false) }
    var pickedFolder by remember { mutableStateOf<Uri?>(null) }
    var cropUri by remember { mutableStateOf<Uri?>(null) }
    var cacheRefresh by remember { mutableIntStateOf(0) }
    var cacheSize by remember { mutableStateOf("…") }
    LaunchedEffect(cacheRefresh) {
        cacheSize = withContext(Dispatchers.IO) {
            try {
                val info = com.velunara.browser.unit.VelunaraCacheManager.calculateCacheSize(context)
                String.format("%.1f MB", info.totalBytes / (1024f * 1024f))
            } catch (_: Exception) { "0.0 MB" }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) cropUri = cacheForCrop(context, uri)
    }
    val syncFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !VelunaraAccountRepository.openSyncFile(context, uri)) say("Couldn't open that file")
    }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            if (showSetup) pickedFolder = uri else VelunaraFolderSync.setFolder(context, uri)
        }
    }

    fun openUrl(url: String) {
        onBack()
        try {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
                    .setClass(context, com.velunara.browser.activity.MainActivity::class.java)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        } catch (_: Exception) {}
    }

    // Sub-overlays that own the back press; everything else is a dialog/sheet that handles its own.
    val hasSubOverlay = showRewards
    if (hasSubOverlay) {
        BackHandler(enabled = true) {
            if (showRewards) showRewards = false
        }
    }
    if (showRewards) com.velunara.browser.account.progress.VelunaraRewardsSheet(onDismiss = { showRewards = false })

    com.velunara.browser.predictive.VelunaraPredictiveShell(
        wrap = wrapPredictive,
        enabled = !hasSubOverlay,
        onBack = onBack,
        backgroundSnapshot = backgroundSnapshot
    ) {
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { com.velunara.browser.ui.containment.VelunaraSnackbarHost(hostState = snackbar) }
            ) { pad ->
                Box(Modifier.fillMaxSize()) {
                    // Real liquid glass header: the list scrolls UNDER it (same as Settings); with glass
                    // off the layout falls back to the stacked Material 3 Expressive header.
                    com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
                        modifier = Modifier.fillMaxSize(),
                        pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "account_page", modifier = Modifier.fillMaxSize()) },
                        header = { headerModifier, headerBackdrop ->
                            ExpressiveHeader(
                                modifier = headerModifier,
                                backdrop = headerBackdrop,
                                title = "Account",
                                subtitle = account.subtitle,
                                onBack = onBack,
                                maxTitleLines = 1,
                                maxSubtitleLines = 1
                            )
                        }
                    ) { topInset ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp, end = 16.dp,
                            top = topInset + 12.dp,
                            bottom = 32.dp + pad.calculateBottomPadding()
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // identity hero
                        item {
                            VelunaraHeroCard(Modifier.fillMaxWidth()) {
                                Column(
                                    Modifier.fillMaxWidth().padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        contentAlignment = Alignment.BottomEnd,
                                        modifier = Modifier.bouncyClickable { showAvatarSheet = true }
                                    ) {
                                        ProfileAvatarDisplay(profile = profile, sizeDp = 96)
                                        Surface(
                                            shape = CircleShape,
                                            color = account.accent ?: MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.CameraAlt, "Change profile picture", Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(14.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clip(CircleShape).clickable { showNameDialog = true }.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            account.title,
                                            style = VelunaraText.pageTitle,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Icon(Icons.Rounded.Edit, "Edit name", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        account.subtitle,
                                        style = VelunaraText.pageSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (profile.bio.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            profile.bio,
                                            style = VelunaraText.cardBody,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    if (configured) {
                                        Button(
                                            onClick = { VelunaraFolderSync.syncNow(context) },
                                            enabled = !syncing,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            if (syncing) {
                                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                            } else {
                                                Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (syncing) "Syncing…" else "Sync now")
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            if (lastSync > 0) "Last synced ${DateUtils.getRelativeTimeSpanString(lastSync)}" else "Not synced yet",
                                            style = VelunaraText.caption,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        Button(onClick = { pickedFolder = null; showSetup = true }, modifier = Modifier.fillMaxWidth()) {
                                            Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Set up sync")
                                        }
                                    }
                                }
                            }
                        }

                        // tabs other devices sent here (only when there are any)
                        if (receivedTabs.isNotEmpty()) {
                            item {
                                Column {
                                    VelunaraSectionLabel("Sent to this device")
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        receivedTabs.forEachIndexed { i, t ->
                                            VelunaraGroupNavigationRow(
                                                title = t.title.ifBlank { t.url },
                                                subtitle = "From ${t.from}",
                                                position = velunaraGroupPositionFor(i, receivedTabs.size),
                                                variant = VelunaraBadgeVariant.TERTIARY,
                                                leadingIcon = { Icon(Icons.Rounded.Devices, null) },
                                                trailingIcon = {
                                                    IconButton(onClick = { VelunaraFolderSync.dismissReceived(context, t.id) }) {
                                                        Icon(Icons.Rounded.Close, "Dismiss")
                                                    }
                                                },
                                                onClick = { VelunaraFolderSync.dismissReceived(context, t.id); openUrl(t.url) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // personalise
                        item {
                            Column {
                                VelunaraSectionLabel("Personalise")
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    VelunaraGroupNavigationRow(
                                        title = "Display name",
                                        subtitle = profile.displayName,
                                        position = velunaraGroupPositionFor(0, 4),
                                        leadingIcon = { Icon(Icons.Rounded.Person, null) },
                                        onClick = { showNameDialog = true }
                                    )
                                    VelunaraGroupNavigationRow(
                                        title = "Bio",
                                        subtitle = profile.bio.ifBlank { "Add a short line about you" },
                                        position = velunaraGroupPositionFor(1, 4),
                                        variant = VelunaraBadgeVariant.SECONDARY,
                                        leadingIcon = { Icon(Icons.Rounded.Description, null) },
                                        onClick = { showBioDialog = true }
                                    )
                                    VelunaraGroupNavigationRow(
                                        title = "Profile picture",
                                        subtitle = if (profile.avatarType == AvatarType.GALLERY_URI) "Your photo" else "Built-in avatar",
                                        position = velunaraGroupPositionFor(2, 4),
                                        variant = VelunaraBadgeVariant.TERTIARY,
                                        leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                                        onClick = { showAvatarSheet = true }
                                    )
                                    VelunaraGroupNavigationRow(
                                        title = "Accent colour",
                                        subtitle = if (account.accent != null) "Custom" else "Follows app theme",
                                        position = velunaraGroupPositionFor(3, 4),
                                        leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                                        onClick = { showAccentDialog = true }
                                    )
                                }
                            }
                        }

                        // sync through your own storage (collapsed by default)
                        item {
                            Column {
                                VelunaraSectionLabel("Sync")
                                if (!configured) {
                                    VelunaraGroupNavigationRow(
                                        title = "Sync through your own storage",
                                        subtitle = "Pick a folder you own. Velunara keeps one encrypted file in it.",
                                        position = velunaraGroupPositionFor(0, 1),
                                        leadingIcon = { Icon(Icons.Rounded.Sync, null) },
                                        onClick = { pickedFolder = null; showSetup = true }
                                    )
                                } else {
                                    val onCount = listOf(bookmarksOn, historyOn, passwordsOn, tabsOn, shortcutsOn, rulesOn).count { it }
                                    VelunaraGroupNavigationRow(
                                        title = "Sync settings",
                                        subtitle = "${folderName ?: "Folder selected"} · $onCount of 6 on · ${otherDevices.size} other device${if (otherDevices.size == 1) "" else "s"}",
                                        position = velunaraGroupPositionFor(0, 1),
                                        leadingIcon = { Icon(Icons.Rounded.Sync, null) },
                                        trailingIcon = { Icon(if (syncExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
                                        onClick = { syncExpanded = !syncExpanded }
                                    )
                                    AnimatedVisibility(
                                        visible = syncExpanded,
                                        enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()),
                                        exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
                                    ) {
                                        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                VelunaraGroupControlRow(
                                                    title = "Bookmarks", subtitle = "Including your reading list",
                                                    checked = bookmarksOn,
                                                    onCheckedChange = { bookmarksOn = it; VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_BOOKMARKS, it) },
                                                    position = velunaraGroupPositionFor(0, 7),
                                                    leadingIcon = { Icon(Icons.Rounded.Bookmark, null) }
                                                )
                                                VelunaraGroupControlRow(
                                                    title = "History", subtitle = "Pages you have visited",
                                                    checked = historyOn,
                                                    onCheckedChange = { historyOn = it; VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_HISTORY, it) },
                                                    position = velunaraGroupPositionFor(1, 7),
                                                    variant = VelunaraBadgeVariant.SECONDARY,
                                                    leadingIcon = { Icon(Icons.Rounded.History, null) }
                                                )
                                                VelunaraGroupControlRow(
                                                    title = "Passwords", subtitle = "Saved logins, encrypted with your passphrase",
                                                    checked = passwordsOn,
                                                    onCheckedChange = { passwordsOn = it; VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_PASSWORDS, it) },
                                                    position = velunaraGroupPositionFor(2, 7),
                                                    variant = VelunaraBadgeVariant.TERTIARY,
                                                    leadingIcon = { Icon(Icons.Rounded.Key, null) }
                                                )
                                                VelunaraGroupControlRow(
                                                    title = "Open tabs", subtitle = "See and send tabs between your devices",
                                                    checked = tabsOn,
                                                    onCheckedChange = { tabsOn = it; VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_TABS, it) },
                                                    position = velunaraGroupPositionFor(3, 7),
                                                    leadingIcon = { Icon(Icons.Rounded.Devices, null) }
                                                )
                                                VelunaraGroupControlRow(
                                                    title = "Home shortcuts", subtitle = "Your start page sites",
                                                    checked = shortcutsOn,
                                                    onCheckedChange = { shortcutsOn = it; VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_SHORTCUTS, it) },
                                                    position = velunaraGroupPositionFor(4, 7),
                                                    variant = VelunaraBadgeVariant.SECONDARY,
                                                    leadingIcon = { Icon(Icons.Rounded.Description, null) }
                                                )
                                                VelunaraGroupControlRow(
                                                    title = "Site rules", subtitle = "Saved, trusted and protected sites",
                                                    checked = rulesOn,
                                                    onCheckedChange = { rulesOn = it; VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_RULES, it) },
                                                    position = velunaraGroupPositionFor(5, 7),
                                                    variant = VelunaraBadgeVariant.TERTIARY,
                                                    leadingIcon = { Icon(Icons.Rounded.Https, null) }
                                                )
                                                VelunaraGroupControlRow(
                                                    title = "Sync automatically", subtitle = "In the background and when you leave Velunara",
                                                    checked = autoOn,
                                                    onCheckedChange = {
                                                        autoOn = it
                                                        VelunaraFolderSync.setOn(context, VelunaraFolderSync.KEY_AUTO, it)
                                                        VelunaraFolderSync.onAutoChanged(context)
                                                    },
                                                    position = velunaraGroupPositionFor(6, 7),
                                                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) }
                                                )
                                            }
                                            com.velunara.browser.ui.kit.TextField(
                                                value = deviceName, onValueChange = { deviceName = it.take(40) }, singleLine = true,
                                                label = { Text("This device's name") }, modifier = Modifier.fillMaxWidth(),
                                                trailingIcon = {
                                                    TextButton(onClick = {
                                                        VelunaraFolderSync.setDeviceName(context, deviceName)
                                                        VelunaraFolderSync.syncNow(context)
                                                        say("Device renamed")
                                                    }) { Text("Save") }
                                                }
                                            )
                                            VelunaraHeroCard(Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                                Column(Modifier.padding(16.dp)) {
                                                    Text("Your other devices", style = VelunaraText.cardTitle)
                                                    if (otherDevices.isEmpty()) {
                                                        Text(
                                                            "None yet. Set up sync with the same folder and passphrase on another device, then sync.",
                                                            style = VelunaraText.cardBody,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    otherDevices.forEach { d: SyncDevice ->
                                                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Rounded.Devices, null, Modifier.size(20.dp))
                                                            Spacer(Modifier.width(10.dp))
                                                            Column(Modifier.weight(1f)) {
                                                                Text(d.name, style = VelunaraText.listItemTitle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                                                Text(
                                                                    "Seen ${DateUtils.getRelativeTimeSpanString(d.lastSeen)} · ${d.tabs.size} tab${if (d.tabs.size == 1) "" else "s"}",
                                                                    style = VelunaraText.listItemMeta,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            val remoteTabs = otherDevices.flatMap { d -> d.tabs.map { t -> d.name to t } }.take(12)
                                            if (tabsOn && remoteTabs.isNotEmpty()) {
                                                Column {
                                                    VelunaraSectionLabel("Tabs on your other devices")
                                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        remoteTabs.forEachIndexed { i, (device, tab) ->
                                                            VelunaraGroupNavigationRow(
                                                                title = tab.title.ifBlank { tab.url },
                                                                subtitle = device,
                                                                position = velunaraGroupPositionFor(i, remoteTabs.size),
                                                                leadingIcon = { Icon(Icons.Rounded.Devices, null) },
                                                                onClick = { openUrl(tab.url) }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                VelunaraGroupNavigationRow(
                                                    title = "Change folder", subtitle = folderName ?: "Pick a different folder",
                                                    position = velunaraGroupPositionFor(0, 3),
                                                    leadingIcon = { Icon(Icons.Rounded.Storage, null) },
                                                    onClick = { folderLauncher.launch(null) }
                                                )
                                                VelunaraGroupNavigationRow(
                                                    title = "Change passphrase", subtitle = "Every device must use the same one",
                                                    position = velunaraGroupPositionFor(1, 3),
                                                    variant = VelunaraBadgeVariant.SECONDARY,
                                                    leadingIcon = { Icon(Icons.Rounded.Key, null) },
                                                    onClick = { showPassphrase = true }
                                                )
                                                VelunaraGroupNavigationRow(
                                                    title = "Turn off sync", subtitle = "Forget the folder and passphrase on this device",
                                                    position = velunaraGroupPositionFor(2, 3),
                                                    variant = VelunaraBadgeVariant.ERROR,
                                                    leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                                    onClick = { showDisconnect = true }
                                                )
                                            }
                                            VelunaraHeroCard(Modifier.fillMaxWidth(), containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    syncMessage?.let {
                                                        Text(it, style = VelunaraText.caption)
                                                    }
                                                    Text(
                                                        "Everything is encrypted on this device before it reaches your folder, so only your passphrase can read it. " +
                                                            "Changes and deletions are merged, and the most recent change to an item wins, so keep your devices' clocks correct. " +
                                                            "To send the page you're on to another device, use Send to device in the page menu.",
                                                        style = VelunaraText.cardBody,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // security & privacy
                        item {
                            Column {
                                VelunaraSectionLabel("Security & privacy")
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    VelunaraGroupNavigationRow(
                                        title = "App lock",
                                        subtitle = if (appLockOn) "On · ${if (appLockType == "PASSWORD") "Passcode" else "Fingerprint"}" else "Off · protect Velunara when it opens",
                                        position = velunaraGroupPositionFor(0, 3),
                                        leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                                        onClick = { if (!VelunaraAccountRepository.openAppLock(context)) say("Couldn't open App Lock") }
                                    )
                                    VelunaraGroupControlRow(
                                        title = "Clear data on exit", subtitle = "Purge cache and history when Velunara closes",
                                        checked = clearOnExit,
                                        onCheckedChange = {
                                            clearOnExit = it
                                            sp.edit().putBoolean("sp_clear_quit", it).putBoolean("sp_clear_on_exit", it).apply()
                                        },
                                        position = velunaraGroupPositionFor(1, 3),
                                        variant = VelunaraBadgeVariant.SECONDARY,
                                        leadingIcon = { Icon(Icons.Rounded.CleaningServices, null) }
                                    )
                                    VelunaraGroupControlRow(
                                        title = "HTTPS-only mode", subtitle = "Upgrade insecure connections",
                                        checked = httpsOnly,
                                        onCheckedChange = {
                                            httpsOnly = it
                                            sp.edit()
                                                .putBoolean("sp_https_only", it)
                                                .putBoolean("profileStandard_httpsOnly", it)
                                                .apply()
                                            try {
                                                com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.syncPreferences(sp)
                                            } catch (_: Throwable) {}
                                        },
                                        position = velunaraGroupPositionFor(2, 3),
                                        variant = VelunaraBadgeVariant.TERTIARY,
                                        leadingIcon = { Icon(Icons.Rounded.Https, null) }
                                    )
                                }
                            }
                        }

                        // data & backup
                        item {
                            Column {
                                VelunaraSectionLabel("Data & backup")
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    VelunaraGroupNavigationRow(
                                        title = "Clear browsing data", subtitle = "Web cache · $cacheSize",
                                        position = velunaraGroupPositionFor(0, 3),
                                        variant = VelunaraBadgeVariant.ERROR,
                                        leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null) },
                                        onClick = { showClearData = true }
                                    )
                                    VelunaraGroupNavigationRow(
                                        title = "Restore from a sync file", subtitle = "Add or replace data from a .psync file",
                                        position = velunaraGroupPositionFor(1, 3),
                                        variant = VelunaraBadgeVariant.TERTIARY,
                                        leadingIcon = { Icon(Icons.Rounded.Storage, null) },
                                        onClick = { syncFileLauncher.launch(arrayOf("*/*")) }
                                    )
                                    VelunaraGroupNavigationRow(
                                        title = "Reset local profile", subtitle = "Remove your name, bio, accent and photo from this device",
                                        position = velunaraGroupPositionFor(2, 3),
                                        variant = VelunaraBadgeVariant.ERROR,
                                        leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                        onClick = { showReset = true }
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
    }

    // dialogs & sheets

    if (showNameDialog) {
        var input by remember { mutableStateOf(profile.displayName) }
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Display name", fontWeight = FontWeight.Bold) },
            text = {
                com.velunara.browser.ui.kit.TextField(
                    value = input,
                    onValueChange = { if (it.length <= VelunaraUserProfileManager.MAX_NAME) input = it },
                    singleLine = true,
                    label = { Text("Name (max ${VelunaraUserProfileManager.MAX_NAME})") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { VelunaraUserProfileManager.updateDisplayName(context, input); showNameDialog = false }, shape = velunaraConnectedShape(1, 2)) { Text("Save") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showNameDialog = false }, shape = velunaraConnectedShape(0, 2)) { Text("Cancel") }
            }
        )
    }

    if (showBioDialog) {
        var input by remember { mutableStateOf(profile.bio) }
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showBioDialog = false },
            title = { Text("Bio", fontWeight = FontWeight.Bold) },
            text = {
                com.velunara.browser.ui.kit.TextField(
                    value = input,
                    onValueChange = { if (it.length <= VelunaraUserProfileManager.MAX_BIO) input = it },
                    maxLines = 3,
                    label = { Text("About you (max ${VelunaraUserProfileManager.MAX_BIO})") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { VelunaraUserProfileManager.updateBio(context, input); showBioDialog = false }, shape = velunaraConnectedShape(1, 2)) { Text("Save") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showBioDialog = false }, shape = velunaraConnectedShape(0, 2)) { Text("Cancel") }
            }
        )
    }

    if (showAccentDialog) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showAccentDialog = false },
            title = { Text("Accent colour", fontWeight = FontWeight.Bold) },
            text = {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VelunaraUserProfileManager.accentChoices.forEach { hex ->
                        val c = VelunaraAccountRepository.parseAccent(hex) ?: Color.Gray
                        val selected = profile.accentColorHex.equals(hex, ignoreCase = true)
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(c)
                                .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                                .clickable { VelunaraUserProfileManager.updateAccent(context, hex); showAccentDialog = false },
                            contentAlignment = Alignment.Center
                        ) { if (selected) Icon(Icons.Rounded.Check, null, tint = Color.White) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { VelunaraUserProfileManager.updateAccent(context, null); showAccentDialog = false }, shape = velunaraConnectedShape(1, 2)) { Text("Use theme") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showAccentDialog = false }, shape = velunaraConnectedShape(0, 2)) { Text("Close") }
            }
        )
    }

    // First-time sync setup: choose a folder, then a passphrase.
    if (showSetup) {
        val prefill = remember { VelunaraFolderSync.importedPassphrase.orEmpty() }
        var pass by remember { mutableStateOf(prefill) }
        var confirm by remember { mutableStateOf(prefill) }
        val valid = pickedFolder != null && pass.length >= 8 && pass == confirm
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showSetup = false },
            title = { Text("Set up sync", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Pick a folder you own, such as one on Google Drive, Nextcloud, Syncthing or your SD card. " +
                            "Use the same folder and passphrase on each device.",
                        style = VelunaraText.dialogBody
                    )
                    FilledTonalButton(onClick = { folderLauncher.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Storage, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            pickedFolder?.let { Uri.decode(it.lastPathSegment ?: "Folder selected") } ?: "Choose folder",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    com.velunara.browser.ui.kit.TextField(
                        value = pass, onValueChange = { pass = it }, singleLine = true,
                        label = { Text("Passphrase (8+ characters)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    com.velunara.browser.ui.kit.TextField(
                        value = confirm, onValueChange = { confirm = it }, singleLine = true,
                        label = { Text("Repeat passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = confirm.isNotEmpty() && confirm != pass,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "If you forget the passphrase, the synced data can't be recovered.",
                        style = VelunaraText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = valid,
                    onClick = {
                        pickedFolder?.let { VelunaraFolderSync.setFolder(context, it) }
                        VelunaraFolderSync.setPassphrase(context, pass)
                        showSetup = false
                        VelunaraFolderSync.syncNow(context)
                    },
                    shape = velunaraConnectedShape(1, 2)
                ) { Text("Start syncing") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showSetup = false }, shape = velunaraConnectedShape(0, 2)) { Text("Cancel") }
            }
        )
    }

    if (showPassphrase) {
        var pass by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var old by remember { mutableStateOf("") }
        val valid = pass.length >= 8 && pass == confirm
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showPassphrase = false },
            title = { Text("Change passphrase", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "To switch to a new passphrase, fill in the current one too: Velunara re-encrypts the synced file, then your " +
                            "other devices need the new passphrase. To just enter the passphrase your other devices already use, " +
                            "leave the current one empty.",
                        style = VelunaraText.caption
                    )
                    com.velunara.browser.ui.kit.TextField(
                        value = old, onValueChange = { old = it }, singleLine = true,
                        label = { Text("Current passphrase (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    com.velunara.browser.ui.kit.TextField(
                        value = pass, onValueChange = { pass = it }, singleLine = true,
                        label = { Text("Passphrase (8+ characters)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    com.velunara.browser.ui.kit.TextField(
                        value = confirm, onValueChange = { confirm = it }, singleLine = true,
                        label = { Text("Repeat passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = confirm.isNotEmpty() && confirm != pass,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = valid,
                    onClick = {
                        showPassphrase = false
                        if (old.isNotBlank()) {
                            VelunaraFolderSync.reencrypt(context, old, pass)
                        } else {
                            VelunaraFolderSync.setPassphrase(context, pass)
                            VelunaraFolderSync.syncNow(context)
                        }
                    },
                    shape = velunaraConnectedShape(1, 2)
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { showPassphrase = false; showResetSync = true }, shape = velunaraConnectedShape(0, 2)) { Text("Forgot it") }
                    FilledTonalButton(onClick = { showPassphrase = false }, shape = velunaraConnectedShape(1, 2)) { Text("Cancel") }
                }
            }
        )
    }

    if (showResetSync) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showResetSync = false },
            title = { Text("Delete synced data?", fontWeight = FontWeight.Bold) },
            text = { Text("This deletes the sync file in your folder. Bookmarks, history and passwords on your devices stay. Pick a new passphrase afterwards and sync again; your other devices must use the same new one.") },
            confirmButton = {
                Button(onClick = { showResetSync = false; VelunaraFolderSync.resetRemote(context) }, shape = velunaraConnectedShape(1, 2)) { Text("Delete") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showResetSync = false }, shape = velunaraConnectedShape(0, 2)) { Text("Cancel") }
            }
        )
    }

    if (showDisconnect) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showDisconnect = false },
            title = { Text("Turn off sync?", fontWeight = FontWeight.Bold) },
            text = { Text("Velunara forgets the folder and passphrase on this device. Your bookmarks and history here stay, and the file in your folder is left as it is.") },
            confirmButton = {
                Button(onClick = { showDisconnect = false; VelunaraFolderSync.disconnect(context); syncExpanded = false }, shape = velunaraConnectedShape(1, 2)) { Text("Turn off") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showDisconnect = false }, shape = velunaraConnectedShape(0, 2)) { Text("Cancel") }
            }
        )
    }

    if (showReset) {
        VelunaraMaterialAlertDialog(
            onDismissRequest = { showReset = false },
            title = { Text("Reset local profile?", fontWeight = FontWeight.Bold) },
            text = { Text("This removes your name, bio, accent colour and photo from this device. Sync settings aren't affected.") },
            confirmButton = {
                Button(onClick = { VelunaraUserProfileManager.resetLocalProfile(context); showReset = false; say("Local profile reset") }, shape = velunaraConnectedShape(1, 2)) { Text("Reset") }
            },
            dismissButton = {
                FilledTonalButton(onClick = { showReset = false }, shape = velunaraConnectedShape(0, 2)) { Text("Cancel") }
            }
        )
    }

    if (showClearData) {
        com.velunara.browser.ui.components.VelunaraClearBrowsingDataDialog(
            onDismiss = { showClearData = false },
            onPerformClear = { cache, cookies, storage, autofill, permissions ->
                showClearData = false
                com.velunara.browser.unit.BrowsingDataManager.clearBrowsingDataAsync(
                    context, cache, cookies, storage, autofill, permissions
                ) {
                    cacheRefresh++
                    say("Selected browsing data cleared")
                }
            }
        )
    }

    if (showAvatarSheet) {
        VelunaraSheet(
            onDismissRequest = { showAvatarSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            dragHandle = null
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Profile picture", style = VelunaraText.sheetTitle)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VelunaraUserProfileManager.builtinAvatarPresets.forEach { (id, _) ->
                        val selected = profile.avatarType == AvatarType.PRESET && profile.avatarPresetId == id
                        Surface(
                            shape = ExpressiveButtonShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                            modifier = Modifier.size(56.dp).bouncyClickable {
                                VelunaraUserProfileManager.updateAvatarPreset(context, id)
                                showAvatarSheet = false
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(getPresetMaterialIcon(id) ?: Icons.Rounded.Person, null, Modifier.size(26.dp))
                            }
                        }
                    }
                }
                VelunaraGroupNavigationRow(
                    title = "Choose a photo", subtitle = "Pick an image and crop it",
                    position = velunaraGroupPositionFor(0, 1),
                    leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, null) },
                    onClick = { showAvatarSheet = false; galleryLauncher.launch("image/*") }
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    cropUri?.let { uri ->
        VelunaraAvatarCropSheet(
            imageUri = uri,
            onDismiss = { cropUri = null },
            onAvatarCropped = { cropUri = null; say("Profile picture updated") }
        )
    }
}

// Copies a picked image into cache so the cropper can always read it, falling back to the original Uri.
private fun cacheForCrop(context: android.content.Context, uri: Uri): Uri {
    return try {
        val temp = java.io.File(context.cacheDir, "temp_avatar_crop.png")
        context.contentResolver.openInputStream(uri)?.use { input ->
            java.io.FileOutputStream(temp).use { out -> input.copyTo(out) }
        }
        if (temp.exists() && temp.length() > 0) Uri.fromFile(temp) else uri
    } catch (_: Exception) {
        uri
    }
}
