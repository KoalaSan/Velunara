package com.velunara.browser.compose.settings.screens
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.ui.components.scrollMotionBlur
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.liquidGlassChrome

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.preference.PreferenceManager
import com.velunara.browser.compose.composable.ContainedLoadingIndicator
import com.velunara.browser.compose.downloads.formatBytes
import com.velunara.browser.compose.downloads.formatSpeed
import com.velunara.browser.compose.settings.viewmodel.MiscSettingsViewModel
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.logger.VelunaraAppLogger
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.VelunaraCrashReportingPicker
import com.velunara.browser.ui.components.VelunaraCrashHistoryDialog
import com.velunara.browser.unit.VelunaraUpdateManager
import com.velunara.browser.unit.VelunaraUpdateUtils
import com.velunara.browser.view.VelunaraToast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R

@Composable
fun UpdaterSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null,
    viewModel: MiscSettingsViewModel = hiltViewModel()
) {
    val checkUpdateOnLaunch by viewModel.checkUpdateOnLaunch.collectAsStateWithLifecycle()

    UpdaterSettingsScreenContent(
        checkUpdateOnLaunch = checkUpdateOnLaunch,
        onCheckUpdateOnLaunchChange = viewModel::setCheckUpdateOnLaunch,
        onNavigateBack = onNavigateBack,
        targetHighlightItemId = targetHighlightItemId,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UpdaterSettingsScreenContent(
    checkUpdateOnLaunch: Boolean,
    onCheckUpdateOnLaunchChange: (Boolean) -> Unit,
    onNavigateBack: () -> Unit,
    targetHighlightItemId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sp = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var showCrashHistory by remember { mutableStateOf(false) }
    var preReleaseEnabled by remember {
        mutableStateOf(sp.getBoolean(VelunaraUpdateUtils.PREF_KEY_PRERELEASE_ENABLED, false))
    }
    var pendingPreRelease by remember { mutableStateOf<Boolean?>(null) }
    var crashReportMode by remember {
        mutableStateOf(sp.getString(VelunaraAppLogger.PREF_CRASH_REPORT_MODE, "off") ?: "off")
    }
    var lastCheckTimestamp by remember {
        mutableLongStateOf(sp.getLong("sp_update_last_check_timestamp", 0L))
    }

    val appVersionName = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0.0"
        } catch (e: Exception) { "1.0.0" }
    }
    val appVersionCode = remember {
        try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
        } catch (e: Exception) { 100L }
    }

    val formattedLastCheck = remember(lastCheckTimestamp) {
        if (lastCheckTimestamp <= 0L) "Never"
        else SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(lastCheckTimestamp))
    }

    if (showCrashHistory) {
        VelunaraCrashHistoryDialog(onDismiss = { showCrashHistory = false })
    }

    pendingPreRelease?.let { enabling ->
        VelunaraPreReleaseSheet(
            isEnabling = enabling,
            onDismiss = { pendingPreRelease = null },
            onConfirm = {
                sp.edit()
                    .putBoolean(VelunaraUpdateUtils.PREF_KEY_PRERELEASE_ENABLED, enabling)
                    .remove("sp_update_skipped_version")
                    .apply()
                preReleaseEnabled = enabling
                pendingPreRelease = null
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "updater_settings", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.settings_cat_updates),
                    subtitle = stringResource(R.string.screen_updater_subtitle),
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
                // Section 1: Inbuilt Update Engine & Tracker
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_update_tracker_releases),
                    iconRes = com.velunara.browser.R.drawable.update_rounded,
                    cardId = "updater_check_now",
                    highlightIds = listOf("updater_check_launch", "misc_check_updates_launch"),
                    targetHighlightId = targetHighlightItemId
                ) {
                    com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.TOP,
                        title = stringResource(R.string.ui_check_for_updates_on_launch),
                        subtitle = stringResource(R.string.ui_automatically_check_for_new_browser),
                        icon = Icons.Rounded.SystemUpdate,
                        checked = checkUpdateOnLaunch,
                        onCheckedChange = onCheckUpdateOnLaunchChange
                    )
                    if (!com.velunara.browser.BuildConfig.IS_PLAY_STORE_BUILD) {
                        com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                            position = com.velunara.browser.ui.containment.VelunaraGroupPosition.MIDDLE,
                            title = stringResource(R.string.ui_check_prereleases),
                            subtitle = stringResource(R.string.ui_check_prereleases_desc),
                            icon = Icons.Rounded.Science,
                            checked = preReleaseEnabled,
                            onCheckedChange = { pendingPreRelease = it }
                        )
                    }
                    // Channel & Version Hero Card
                    val isGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
                    val channelCardShape = com.velunara.browser.ui.containment.velunaraGroupShape(com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM)
                    Surface(
                        shape = channelCardShape,
                        color = com.velunara.browser.ui.containment.velunaraGroupSurfaceColor(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isGlass) Modifier.liquidGlassChrome(channelCardShape, enabled = true) else Modifier)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = ExpressiveButtonShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.RocketLaunch,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.ui_velunara_v, appVersionName, appVersionCode),
                                        style = VelunaraText.cardTitle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    val channelSubtitle = if (com.velunara.browser.BuildConfig.IS_PLAY_STORE_BUILD) {
                                        "Channel: Google Play • Last Checked: $formattedLastCheck"
                                    } else {
                                        stringResource(
                                            if (preReleaseEnabled) R.string.ui_channel_github_prerelease_last_checked
                                            else R.string.ui_channel_github_official_last_checked,
                                            formattedLastCheck
                                        )
                                    }
                                    Text(
                                        text = channelSubtitle,
                                        style = VelunaraText.cardBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (!com.velunara.browser.BuildConfig.IS_PLAY_STORE_BUILD) {
                                val activeUpdateState by VelunaraUpdateManager.downloadState.collectAsStateWithLifecycle()
                                LaunchedEffect(Unit) {
                                    VelunaraUpdateManager.initialize(context)
                                }

                                when (val state = activeUpdateState) {
                                    is VelunaraUpdateManager.UpdateDownloadState.Downloading -> {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(ExpressiveButtonShape)
                                                                .background(MaterialTheme.colorScheme.primary)
                                                        )
                                                        Text(
                                                            text = "Downloading v${state.version}",
                                                            style = VelunaraText.cardTitle,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Text(
                                                        text = "${state.progress}%",
                                                        style = VelunaraText.value,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                LinearWavyProgressIndicator(
                                                    progress = { (state.progress / 100f).coerceIn(0f, 1f) },
                                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    val downloadedStr = formatBytes(state.downloadedBytes)
                                                    val totalStr = if (state.totalBytes > 0) formatBytes(state.totalBytes) else "..."
                                                    Text(
                                                        text = "$downloadedStr / $totalStr",
                                                        style = VelunaraText.listItemMeta,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = if (state.bytesPerSecond > 0) formatSpeed(state.bytesPerSecond) else "Connecting...",
                                                        style = VelunaraText.listItemMeta,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            VelunaraUpdateManager.pauseUpdateDownload(context)
                                                        },
                                                        shape = RoundedCornerShape(50.dp),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                            contentColor = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    ) {
                                                        Icon(Icons.Rounded.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(6.dp))
                                                        Text("Pause")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    is VelunaraUpdateManager.UpdateDownloadState.Paused -> {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(ExpressiveButtonShape)
                                                                .background(MaterialTheme.colorScheme.tertiary)
                                                        )
                                                        Text(
                                                            text = "Update Paused (${state.progress}%)",
                                                            style = VelunaraText.cardTitle,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Button(
                                                            onClick = {
                                                                VelunaraUpdateManager.resumeUpdateDownload(context)
                                                            },
                                                            shape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("Resume")
                                                        }
                                                        FilledTonalButton(
                                                            onClick = {
                                                                VelunaraUpdateManager.cancelUpdateDownload(context)
                                                            },
                                                            shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp),
                                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                                contentColor = MaterialTheme.colorScheme.onSurface
                                                            )
                                                        ) {
                                                            Text("Cancel")
                                                        }
                                                    }
                                                }
                                                LinearWavyProgressIndicator(
                                                    progress = { (state.progress / 100f).coerceIn(0f, 1f) },
                                                    modifier = Modifier.fillMaxWidth().height(8.dp),
                                                    color = MaterialTheme.colorScheme.tertiary,
                                                    trackColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                                                )
                                            }
                                        }
                                    }
                                    is VelunaraUpdateManager.UpdateDownloadState.Completed -> {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .background(Color(0xFF2E7D32).copy(alpha = 0.15f), ExpressiveButtonShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = Color(0xFF2E7D32),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    Column {
                                                        Text(
                                                            text = "Update Ready to Install",
                                                            style = VelunaraText.cardTitle,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                                        )
                                                        Text(
                                                            text = "Velunara v${state.version} downloaded",
                                                            style = VelunaraText.cardBody,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                                        )
                                                    }
                                                }
                                                Button(
                                                    onClick = {
                                                        VelunaraUpdateManager.installActiveUpdate(context)
                                                    },
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Icon(Icons.Rounded.DownloadDone, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Install")
                                                }
                                            }
                                        }
                                    }
                                    else -> {}
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isCheckingUpdate) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(42.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ContainedLoadingIndicator(modifier = Modifier.size(32.dp))
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            isCheckingUpdate = true
                                            var act: Activity? = null
                                            var ctx = context
                                            while (ctx is ContextWrapper) {
                                                if (ctx is Activity) {
                                                    act = ctx
                                                    break
                                                }
                                                ctx = ctx.baseContext
                                            }
                                            if (act != null) {
                                                VelunaraUpdateUtils.checkForUpdates(act, false) {
                                                    isCheckingUpdate = false
                                                    lastCheckTimestamp = System.currentTimeMillis()
                                                }
                                            } else {
                                                isCheckingUpdate = false
                                                VelunaraToast.show(context, "Checking for updates...")
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        shape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(stringResource(R.string.ui_check_now), style = VelunaraText.button, maxLines = 1, softWrap = false)
                                    }

                                    FilledTonalButton(
                                        onClick = {
                                            var act: Activity? = null
                                            var ctx = context
                                            while (ctx is ContextWrapper) {
                                                if (ctx is Activity) {
                                                    act = ctx
                                                    break
                                                }
                                                ctx = ctx.baseContext
                                            }
                                            if (act != null) {
                                                com.velunara.browser.ui.components.VelunaraUpdateSheetBridge.showChangelogHistorySheet(act as androidx.activity.ComponentActivity)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                        shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(stringResource(R.string.ui_changelog), style = VelunaraText.button, maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }

                // Section 2: Crash Reporting & Diagnostic Tracker (Inspired by Essentials)
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_crash_reporting_diagnostics),
                    icon = Icons.Rounded.BugReport,
                    cardId = "updater_crash_reporting",
                    targetHighlightId = targetHighlightItemId
                ) {
                    VelunaraCrashReportingPicker(
                        selectedMode = crashReportMode,
                        onModeSelected = { mode ->
                            crashReportMode = mode
                            sp.edit().putString(VelunaraAppLogger.PREF_CRASH_REPORT_MODE, mode).apply()
                            VelunaraToast.show(
                                context,
                                context.getString(
                                    if (mode == "auto") R.string.ui_crash_reporting_auto
                                    else R.string.ui_crash_reporting_off
                                )
                            )
                        }
                    )
                    // Review history before sharing any diagnostic report.
                    com.velunara.browser.ui.containment.VelunaraGroupRow(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.ui_crash_history),
                        position = com.velunara.browser.ui.containment.VelunaraGroupPosition.BOTTOM,
                        onClick = {
                            showCrashHistory = true
                        }
                    )
                }

                Spacer(Modifier.height(32.dp))
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VelunaraPreReleaseSheet(
    isEnabling: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    com.velunara.browser.ui.containment.VelunaraSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(
                    if (isEnabling) R.string.ui_prerelease_enable_title else R.string.ui_prerelease_disable_title
                ),
                style = VelunaraText.sheetTitle,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(
                    if (isEnabling) R.string.ui_prerelease_enable_desc else R.string.ui_prerelease_disable_desc
                ),
                style = VelunaraText.dialogBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilledTonalButton(onClick = onDismiss, shape = com.velunara.browser.ui.containment.velunaraConnectedShape(0, 2), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_prerelease_abort))
                }
                com.velunara.browser.ui.kit.Button(onClick = onConfirm, shape = com.velunara.browser.ui.containment.velunaraConnectedShape(1, 2), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_prerelease_continue))
                }
            }
        }
    }
}
