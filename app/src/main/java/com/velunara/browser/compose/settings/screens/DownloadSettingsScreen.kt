package com.velunara.browser.compose.settings.screens
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.Button
import com.velunara.browser.ui.components.scrollMotionBlur
import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.containment.VelunaraSettingsSection

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.velunara.browser.compose.downloads.LiveUpdateNotificationManager
import com.velunara.browser.compose.settings.viewmodel.DownloadSettingsViewModel
import com.velunara.browser.download.VelunaraBatteryOptimization
import com.velunara.browser.download.VelunaraParallelFetchClient
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.unit.ExternalDownloadManagerHelper
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.velunara.browser.R
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun DownloadSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    viewModel: DownloadSettingsViewModel = hiltViewModel()
) {
    val downloadManagerMode by viewModel.downloadManagerMode.collectAsStateWithLifecycle()
    val confirmDownloadDelete by viewModel.confirmDownloadDelete.collectAsStateWithLifecycle()
    val deleteDownloadFile by viewModel.deleteDownloadFile.collectAsStateWithLifecycle()
    val autoPreviewDownloadedImages by viewModel.autoPreviewDownloadedImages.collectAsStateWithLifecycle()
    val liveUpdates by viewModel.liveUpdates.collectAsStateWithLifecycle()

    DownloadSettingsScreenContent(
        downloadManagerMode = downloadManagerMode,
        confirmFileDelete = confirmDownloadDelete,
        deleteFromStorage = deleteDownloadFile,
        autoPreviewDownloadedImages = autoPreviewDownloadedImages,
        liveUpdates = liveUpdates,
        onDownloadManagerModeChange = viewModel::setDownloadManagerMode,
        onConfirmFileDeleteChange = viewModel::setConfirmDownloadDelete,
        onDeleteFromStorageChange = viewModel::setDeleteDownloadFile,
        onAutoPreviewDownloadedImagesChange = viewModel::setAutoPreviewDownloadedImages,
        onLiveUpdatesChange = viewModel::setLiveUpdates,
        onNavigateBack = onNavigateBack,
        targetHighlightItemId = targetHighlightItemId,
        modifier = modifier,
        viewModel = viewModel
    )
}

@Composable
fun DownloadSettingsScreenContent(
    downloadManagerMode: String,
    confirmFileDelete: Boolean,
    deleteFromStorage: Boolean,
    autoPreviewDownloadedImages: Boolean,
    liveUpdates: Boolean,
    onDownloadManagerModeChange: (String) -> Unit,
    onConfirmFileDeleteChange: (Boolean) -> Unit,
    onDeleteFromStorageChange: (Boolean) -> Unit,
    onAutoPreviewDownloadedImagesChange: (Boolean) -> Unit,
    onLiveUpdatesChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    targetHighlightItemId: String? = null,
    modifier: Modifier = Modifier,
    viewModel: DownloadSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val installedDownloaders = remember(context) {
        ExternalDownloadManagerHelper.getInstalledDownloaders(context)
    }

    val smartRouting by viewModel.smartDownloadRouting.collectAsStateWithLifecycle()
    val parallelEnabled by viewModel.parallelDownloads.collectAsStateWithLifecycle()
    val connections by viewModel.parallelConnections.collectAsStateWithLifecycle()
    val maxConcurrent by viewModel.maxConcurrentDownloads.collectAsStateWithLifecycle()
    val wifiOnly by viewModel.wifiOnlyDownloads.collectAsStateWithLifecycle()
    val speedLimit by viewModel.downloadSpeedLimitKBps.collectAsStateWithLifecycle()
    val verify by viewModel.verifyDownloadChecksums.collectAsStateWithLifecycle()
    val postActionsJson by viewModel.postDownloadActionsJson.collectAsStateWithLifecycle()
    val offerClipboard by viewModel.offerClipboardImport.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "download_settings", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.settings_cat_downloads),
                    subtitle = stringResource(R.string.screen_download_subtitle),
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
                // Download Deletion Card
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_download_deletion),
                    icon = Icons.Rounded.Delete,
                    cardId = "misc_download_delete",
                    targetHighlightId = targetHighlightItemId
                ) {
                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_confirm_file_deletion),
                                    subtitle = stringResource(R.string.ui_ask_before_removing_a_download),
                                    icon = Icons.Rounded.HelpOutline,
                                    checked = confirmFileDelete,
                                    position = position,
                                    onCheckedChange = onConfirmFileDeleteChange
                                )
                            }
                            1 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_delete_file_from_storage),
                                    subtitle = stringResource(R.string.ui_use_this_as_the_default),
                                    icon = Icons.Rounded.DeleteForever,
                                    checked = deleteFromStorage,
                                    position = position,
                                    onCheckedChange = onDeleteFromStorageChange
                                )
                            }
                        }
                    }
                }

                // Download behavior (preview + live updates)
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_download_behavior),
                    icon = Icons.Rounded.Tune,
                    cardId = "misc_download_behavior",
                    targetHighlightId = targetHighlightItemId
                ) {

                    var showPromotedSettingsDialog by remember { mutableStateOf(false) }

                    if (showPromotedSettingsDialog) {
                        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
                            onDismissRequest = { showPromotedSettingsDialog = false },
                            icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null) },
                            title = { Text(text = stringResource(R.string.ui_promoted_live_updates)) },
                            text = { Text(text = stringResource(R.string.ui_your_device_supports_promoted_status)) },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showPromotedSettingsDialog = false
                                        try {
                                            context.startActivity(LiveUpdateNotificationManager.getLiveNotificationSettingsIntent(context))
                                        } catch (_: Exception) {
                                            context.startActivity(
                                                android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = android.net.Uri.parse("package:${context.packageName}")
                                                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    }
                                ) { Text(stringResource(R.string.ui_open_settings)) }
                            },
                            dismissButton = {
                                TextButton(onClick = { showPromotedSettingsDialog = false }) {
                                    Text(stringResource(R.string.ui_dismiss))
                                }
                            }
                        )
                    }

                    val notifPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { isGranted ->
                        if (isGranted) {
                            onLiveUpdatesChange(true)
                            if (Build.VERSION.SDK_INT >= 36 && !LiveUpdateNotificationManager.canPostPromotedNotifications(context)) {
                                showPromotedSettingsDialog = true
                            }
                        } else {
                            onLiveUpdatesChange(false)
                        }
                    }

                    val notificationsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 3) { index, rowPosition ->
                        when (index) {
                            0 -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = stringResource(R.string.ui_auto_preview_downloaded_images),
                                subtitle = stringResource(R.string.ui_show_downloaded_photos_in_the),
                                icon = Icons.Rounded.Image,
                                checked = autoPreviewDownloadedImages,
                                position = rowPosition,
                                onCheckedChange = onAutoPreviewDownloadedImagesChange
                            )
                            1 -> {
                                com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                    title = "Smart download routing",
                                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                                        "Sort finished downloads into Velunara subfolders by type (Images, Video, Audio, Documents, Apps). Files are moved right after they complete."
                                    else
                                        "Automatically sort downloaded files into subfolders by type (Images, Video, Audio, Documents, Apps)",
                                    icon = Icons.Rounded.FolderSpecial,
                                    checked = smartRouting,
                                    position = rowPosition,
                                    onCheckedChange = { viewModel.setSmartDownloadRouting(it) }
                                )
                            }
                            else -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = stringResource(R.string.ui_live_updates_alerts),
                                subtitle = stringResource(R.string.live_updates_sub),
                                icon = Icons.Rounded.NotificationsActive,
                                checked = liveUpdates && notificationsAllowed,
                                position = rowPosition,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsAllowed) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onLiveUpdatesChange(enabled)
                                        if (enabled && Build.VERSION.SDK_INT >= 36 && !LiveUpdateNotificationManager.canPostPromotedNotifications(context)) {
                                            showPromotedSettingsDialog = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Speed & background reliability (parallel connections, battery exemption)
                VelunaraSettingsSection(
                    title = "Speed & reliability",
                    icon = Icons.Rounded.Speed,
                    cardId = "misc_download_speed",
                    targetHighlightId = targetHighlightItemId
                ) {
                    var batteryExempt by remember { mutableStateOf(VelunaraBatteryOptimization.isExempt(context)) }
                    DisposableEffect(context) {
                        val owner = context as? androidx.lifecycle.LifecycleOwner
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                batteryExempt = VelunaraBatteryOptimization.isExempt(context)
                            }
                        }
                        owner?.lifecycle?.addObserver(observer)
                        onDispose { owner?.lifecycle?.removeObserver(observer) }
                    }

                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 3) { rowIndex, rowPosition ->
                        when (rowIndex) {
                            0 -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = "Parallel downloads",
                                subtitle = "Fetch big files over several connections at once. Falls back to a single stream on servers that don't support it.",
                                icon = Icons.Rounded.Speed,
                                checked = parallelEnabled,
                                position = rowPosition,
                                onCheckedChange = { viewModel.setParallelDownloads(it) }
                            )
                            1 -> com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                position = rowPosition,
                                modifier = Modifier.graphicsLayer { alpha = if (parallelEnabled) 1f else 0.55f },
                                onClick = {
                                    if (parallelEnabled) {
                                        val options = listOf(2, 4, 6, 8)
                                        viewModel.setParallelConnections(options[(options.indexOf(connections) + 1).mod(options.size)])
                                    }
                                },
                                leading = {
                                    com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                        icon = Icons.Rounded.Tune,
                                        variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text(
                                        text = "Connections per download",
                                        style = VelunaraText.rowTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (parallelEnabled) {
                                            "Tap to change. More is faster on slow servers, but some hosts limit it (Velunara backs off automatically). Applies to new downloads."
                                        } else {
                                            "Enable Parallel downloads above to adjust connections per download."
                                        },
                                        style = VelunaraText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailing = {
                                    Text(
                                        text = if (parallelEnabled) "$connections" else "Off",
                                        style = VelunaraText.value,
                                        color = if (parallelEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                            else -> com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                position = rowPosition,
                                onClick = { if (!batteryExempt) VelunaraBatteryOptimization.requestExemption(context) },
                                leading = {
                                    com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                        icon = Icons.Rounded.BatteryAlert,
                                        variant = if (batteryExempt) com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY
                                        else com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text(
                                        text = "Background downloads",
                                        style = VelunaraText.rowTitle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (batteryExempt) "Unrestricted: downloads keep running with the screen off."
                                        else "Restricted: Android may pause downloads when the screen locks. Tap to allow.",
                                        style = VelunaraText.rowSubtitle,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            )
                        }
                    }
                }

                // Queue, limits & post-download actions
                VelunaraSettingsSection(
                    title = "Queue & limits",
                    icon = Icons.Rounded.Tune,
                    cardId = "misc_download_queue",
                    targetHighlightId = targetHighlightItemId
                ) {
                    var showPostActionsDialog by remember { mutableStateOf(false) }
                    val parsedRules = remember(postActionsJson) {
                        com.velunara.browser.download.VelunaraPostDownload.parseRules(postActionsJson)
                    }
                    val enabledPostActions = remember(parsedRules) {
                        parsedRules.firstOrNull { it.category == "ANY" }?.actions.orEmpty().toSet()
                    }
                    if (showPostActionsDialog) {
                        var draftActions by remember(postActionsJson) { mutableStateOf(enabledPostActions) }
                        val allActions = listOf(
                            com.velunara.browser.download.VelunaraPostDownload.Action.UNZIP to "Unzip archives (.zip)",
                            com.velunara.browser.download.VelunaraPostDownload.Action.MOVE_TO_CATEGORY to "Move to category folder",
                            com.velunara.browser.download.VelunaraPostDownload.Action.MEDIA_SCAN to "Scan into media library",
                            com.velunara.browser.download.VelunaraPostDownload.Action.OPEN to "Open automatically when done"
                        )
                        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
                            onDismissRequest = { showPostActionsDialog = false },
                            icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                            title = { Text("Post-download actions") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    allActions.forEach { (act, label) ->
                                        val checked = draftActions.contains(act)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    draftActions = if (checked) draftActions - act else draftActions + act
                                                }
                                                .padding(vertical = 8.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { on ->
                                                    draftActions = if (on) draftActions + act else draftActions - act
                                                }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(label, style = VelunaraText.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                Button(onClick = {
                                    val otherRules = parsedRules.filterNot { it.category == "ANY" }
                                    val newRules = listOf(
                                        com.velunara.browser.download.VelunaraPostDownload.Rule("ANY", draftActions.toList())
                                    ) + otherRules
                                    viewModel.setPostDownloadActionsJson(
                                        com.velunara.browser.download.VelunaraPostDownload.rulesToJson(newRules)
                                    )
                                    showPostActionsDialog = false
                                }) {
                                    Text(stringResource(R.string.ui_save))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showPostActionsDialog = false }) {
                                    Text(stringResource(R.string.ui_cancel))
                                }
                            }
                        )
                    }

                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 6) { rowIndex, rowPosition ->
                        when (rowIndex) {
                            0 -> com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                position = rowPosition,
                                onClick = {
                                    viewModel.setMaxConcurrentDownloads(if (maxConcurrent >= 6) 1 else maxConcurrent + 1)
                                },
                                leading = {
                                    com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                        icon = Icons.Rounded.Tune,
                                        variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text("Simultaneous downloads", style = VelunaraText.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Extra downloads wait in the queue. Tap to change.", style = VelunaraText.rowSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                trailing = {
                                    Text("$maxConcurrent", style = VelunaraText.value, color = MaterialTheme.colorScheme.primary)
                                }
                            )
                            1 -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = "Wi-Fi only",
                                subtitle = "Pause downloads on mobile data and resume on Wi-Fi.",
                                icon = Icons.Rounded.Speed,
                                checked = wifiOnly,
                                position = rowPosition,
                                onCheckedChange = { viewModel.setWifiOnlyDownloads(it) }
                            )
                            2 -> com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                position = rowPosition,
                                onClick = {
                                    val steps = listOf(0, 256, 512, 1024, 2048, 5120)
                                    viewModel.setDownloadSpeedLimitKBps(steps[(steps.indexOf(speedLimit).takeIf { it >= 0 } ?: -1).plus(1).mod(steps.size)])
                                },
                                leading = {
                                    com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                        icon = Icons.Rounded.Speed,
                                        variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text("Speed limit", style = VelunaraText.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                                    Text("Caps total download speed. Tap to change. Applies to downloads Velunara fetches itself.", style = VelunaraText.rowSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                trailing = {
                                    Text(if (speedLimit == 0) "Off" else if (speedLimit >= 1024) "${speedLimit / 1024} MB/s" else "$speedLimit KB/s", style = VelunaraText.value, color = MaterialTheme.colorScheme.primary)
                                }
                            )
                            3 -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = "Verify checksums",
                                subtitle = "Check the file against the hash the server provides (Digest / Content-MD5) and show the result.",
                                icon = Icons.Rounded.FolderSpecial,
                                checked = verify,
                                position = rowPosition,
                                onCheckedChange = { viewModel.setVerifyDownloadChecksums(it) }
                            )
                            4 -> com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                position = rowPosition,
                                onClick = { showPostActionsDialog = true },
                                leading = {
                                    com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                        icon = Icons.Rounded.AutoFixHigh,
                                        variant = com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                    )
                                },
                                content = {
                                    Text("Post-download actions", style = VelunaraText.rowTitle, color = MaterialTheme.colorScheme.onSurface)
                                    val summary = if (enabledPostActions.isEmpty()) {
                                        "None"
                                    } else {
                                        enabledPostActions.joinToString(", ") {
                                            when (it) {
                                                com.velunara.browser.download.VelunaraPostDownload.Action.UNZIP -> "Unzip"
                                                com.velunara.browser.download.VelunaraPostDownload.Action.MOVE_TO_CATEGORY -> "Organize"
                                                com.velunara.browser.download.VelunaraPostDownload.Action.MEDIA_SCAN -> "Media scan"
                                                com.velunara.browser.download.VelunaraPostDownload.Action.OPEN -> "Auto-open"
                                            }
                                        }
                                    }
                                    Text("Actions run automatically when a download finishes ($summary).", style = VelunaraText.rowSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                trailing = {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            )
                            else -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                                title = "Offer to import copied links",
                                subtitle = "When Velunara opens with links on the clipboard, offer to add them. Off by default; the clipboard is only read when Velunara opens.",
                                icon = Icons.Rounded.FolderSpecial,
                                checked = offerClipboard,
                                position = rowPosition,
                                onCheckedChange = { viewModel.setOfferClipboardImport(it) }
                            )
                        }
                    }
                }

                // Default Download Manager Card
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_default_download_manager),
                    icon = Icons.Rounded.Download,
                    cardId = "misc_download",
                    targetHighlightId = targetHighlightItemId
                ) {
                    Text(
                        text = stringResource(R.string.ui_choose_whether_downloads_are_handled),
                        style = VelunaraText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    val totalOptions = 2 + installedDownloaders.size
                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = totalOptions) { index, position ->
                        when {
                            index == 0 -> {
                                val isInApp = downloadManagerMode == ExternalDownloadManagerHelper.MODE_IN_APP
                                com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                    position = position,
                                    selected = isInApp,
                                    onClick = { onDownloadManagerModeChange(ExternalDownloadManagerHelper.MODE_IN_APP) },
                                    leading = {
                                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                            icon = Icons.Rounded.Speed,
                                            variant = if (isInApp) com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY else com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                        )
                                    },
                                    content = {
                                        Text(
                                            text = stringResource(R.string.ui_in_app_downloader_fast_multi),
                                            style = VelunaraText.rowTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_native_velunara_accelerated_downloader_wi),
                                            style = VelunaraText.rowSubtitle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailing = {
                                        RadioButton(
                                            selected = isInApp,
                                            onClick = { onDownloadManagerModeChange(ExternalDownloadManagerHelper.MODE_IN_APP) }
                                        )
                                    }
                                )
                            }
                            index <= installedDownloaders.size -> {
                                val downloader = installedDownloaders[index - 1]
                                val isSelected = downloadManagerMode.equals(downloader.key, ignoreCase = true)
                                com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                    position = position,
                                    selected = isSelected,
                                    onClick = { onDownloadManagerModeChange(downloader.key) },
                                    leading = {
                                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                            icon = Icons.Rounded.OpenInNew,
                                            variant = if (isSelected) com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY else com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                        )
                                    },
                                    content = {
                                        Text(
                                            text = downloader.displayName,
                                            style = VelunaraText.rowTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_installed_external_download_manager_wi),
                                            style = VelunaraText.rowSubtitle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailing = {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { onDownloadManagerModeChange(downloader.key) }
                                        )
                                    }
                                )
                            }
                            else -> {
                                val isExternalAuto = downloadManagerMode != ExternalDownloadManagerHelper.MODE_IN_APP &&
                                    installedDownloaders.none { it.key.equals(downloadManagerMode, ignoreCase = true) }
                                com.velunara.browser.ui.containment.VelunaraGroupListRow(
                                    position = position,
                                    selected = isExternalAuto,
                                    onClick = { onDownloadManagerModeChange(ExternalDownloadManagerHelper.MODE_EXTERNAL_AUTO) },
                                    leading = {
                                        com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                                            icon = Icons.Rounded.OpenInNew,
                                            variant = if (isExternalAuto) com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY else com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL
                                        )
                                    },
                                    content = {
                                        Text(
                                            text = stringResource(R.string.ui_external_app_auto_chooser),
                                            style = VelunaraText.rowTitle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.ui_prompt_system_chooser_or_dispatch),
                                            style = VelunaraText.rowSubtitle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailing = {
                                        RadioButton(
                                            selected = isExternalAuto,
                                            onClick = { onDownloadManagerModeChange(ExternalDownloadManagerHelper.MODE_EXTERNAL_AUTO) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

