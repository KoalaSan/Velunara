package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.components.scrollMotionBlur

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import com.velunara.browser.ui.components.velunaraTouchFeedback
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.containment.VelunaraHeroCard
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.unit.VelunaraBackupManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.velunara.browser.passwords.VelunaraCredentialVault
import com.velunara.browser.view.VelunaraToast
import com.velunara.browser.R

@Composable
fun DataBackupSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null
) {
    val context = LocalContext.current

    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }

    var backupBookmarks by remember { mutableStateOf(true) }
    var backupHistory by remember { mutableStateOf(true) }
    var backupStartSites by remember { mutableStateOf(true) }
    var backupTabSessions by remember { mutableStateOf(true) }
    var backupSavedSites by remember { mutableStateOf(true) }
    var backupSettings by remember { mutableStateOf(true) }

    var restoreBookmarks by remember { mutableStateOf(true) }
    var restoreHistory by remember { mutableStateOf(true) }
    var restoreStartSites by remember { mutableStateOf(true) }
    var restoreTabSessions by remember { mutableStateOf(true) }
    var restoreSavedSites by remember { mutableStateOf(true) }
    var restoreSettings by remember { mutableStateOf(true) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            VelunaraBackupManager.backupToUri(
                context,
                uri,
                backupBookmarks,
                backupHistory,
                backupStartSites,
                backupTabSessions,
                backupSavedSites,
                backupSettings
            )
        }
    }

    // Passwords: always password-encrypted (AES-GCM via VelunaraCredentialVault), never plain text
    var showPasswordsDialog by remember { mutableStateOf(false) }
    var vaultPassword by remember { mutableStateOf("") }
    var pendingVaultExport by remember { mutableStateOf<String?>(null) }

    val vaultExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingVaultExport
        pendingVaultExport = null
        if (uri != null && content != null) {
            try {
                context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.toByteArray(Charsets.UTF_8)) }
                VelunaraToast.show(context, "Passwords exported (encrypted)")
            } catch (e: Exception) {
                VelunaraToast.show(context, "Export failed: ${e.message}")
            }
        }
    }
    val vaultImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("Could not open the file")
                VelunaraCredentialVault.init(context)
                val n = VelunaraCredentialVault.importWithPasswordOrThrow(text, vaultPassword)
                VelunaraToast.show(context, "Imported $n passwords")
                vaultPassword = ""
            } catch (e: Exception) {
                VelunaraToast.show(context, e.message ?: "Import failed (wrong password?)")
            }
        }
    }

    var showRestorePicker by remember { mutableStateOf(false) }
    val systemRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            VelunaraBackupManager.restoreFromUri(
                context,
                uri,
                restoreBookmarks,
                restoreHistory,
                restoreStartSites,
                restoreTabSessions,
                restoreSavedSites,
                restoreSettings
            )
        }
    }


    if (showBackupDialog) {
        val allSelected = backupBookmarks && backupHistory && backupStartSites && backupTabSessions && backupSavedSites && backupSettings
        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
            onDismissRequest = { showBackupDialog = false },
            shape = RoundedCornerShape(32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            icon = {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.ui_backup_options_json),
                    style = VelunaraText.dialogTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                // VelunaraMaterialAlertDialog already scrolls its content; a nested verticalScroll crashes.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.ui_data_to_include),
                            style = VelunaraText.sectionHeader,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                val target = !allSelected
                                backupBookmarks = target
                                backupHistory = target
                                backupStartSites = target
                                backupTabSessions = target
                                backupSavedSites = target
                                backupSettings = target
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(if (allSelected) R.string.ui_deselect_all else R.string.ui_select_all),
                                style = VelunaraText.button
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            BackupOptionRow(
                                icon = Icons.Rounded.Bookmarks,
                                label = stringResource(R.string.ui_bookmarks),
                                checked = backupBookmarks,
                                onCheckedChange = { backupBookmarks = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.History,
                                label = stringResource(R.string.ui_browsing_history),
                                checked = backupHistory,
                                onCheckedChange = { backupHistory = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.Home,
                                label = stringResource(R.string.ui_home_screen_top_sites_shortcuts),
                                checked = backupStartSites,
                                onCheckedChange = { backupStartSites = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.Tab,
                                label = stringResource(R.string.ui_open_tabs_tab_groups),
                                checked = backupTabSessions,
                                onCheckedChange = { backupTabSessions = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.VpnLock,
                                label = stringResource(R.string.ui_site_whitelists_profiles),
                                checked = backupSavedSites,
                                onCheckedChange = { backupSavedSites = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.Tune,
                                label = stringResource(R.string.ui_browser_themes_accessibility_settings),
                                checked = backupSettings,
                                onCheckedChange = { backupSettings = it }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Secondary action buttons (Export Passwords & Custom Folder - connected segmented pair)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                showBackupDialog = false
                                showPasswordsDialog = true
                            },
                            shape = RoundedCornerShape(topStart = 50.dp, bottomStart = 50.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.ui_export_passwords),
                                style = VelunaraText.rowTitle
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                showBackupDialog = false
                                createBackupLauncher.launch("velunara_browser_backup.json")
                            },
                            shape = RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 50.dp, bottomEnd = 50.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.ui_custom_folder),
                                style = VelunaraText.rowTitle
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBackupDialog = false
                        VelunaraBackupManager.backupToDownloadManager(
                            context,
                            backupBookmarks,
                            backupHistory,
                            backupStartSites,
                            backupTabSessions,
                            backupSavedSites,
                            backupSettings
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.ui_download),
                        style = VelunaraText.button
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBackupDialog = false },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(
                        stringResource(R.string.ui_cancel),
                        style = VelunaraText.button
                    )
                }
            }
        )
    }

    if (showRestoreDialog) {
        val allRestoreSelected = restoreBookmarks && restoreHistory && restoreStartSites && restoreTabSessions && restoreSavedSites && restoreSettings
        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            shape = RoundedCornerShape(32.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            icon = {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = stringResource(R.string.ui_restore_options_json),
                    style = VelunaraText.dialogTitle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                // VelunaraMaterialAlertDialog already scrolls its content; a nested verticalScroll crashes.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.ui_data_to_restore),
                            style = VelunaraText.sectionHeader,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        TextButton(
                            onClick = {
                                val target = !allRestoreSelected
                                restoreBookmarks = target
                                restoreHistory = target
                                restoreStartSites = target
                                restoreTabSessions = target
                                restoreSavedSites = target
                                restoreSettings = target
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(if (allRestoreSelected) R.string.ui_deselect_all else R.string.ui_select_all),
                                style = VelunaraText.button
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            BackupOptionRow(
                                icon = Icons.Rounded.Bookmarks,
                                label = stringResource(R.string.ui_bookmarks),
                                checked = restoreBookmarks,
                                onCheckedChange = { restoreBookmarks = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.History,
                                label = stringResource(R.string.ui_browsing_history),
                                checked = restoreHistory,
                                onCheckedChange = { restoreHistory = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.Home,
                                label = stringResource(R.string.ui_home_screen_top_sites_shortcuts),
                                checked = restoreStartSites,
                                onCheckedChange = { restoreStartSites = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.Tab,
                                label = stringResource(R.string.ui_open_tabs_tab_groups),
                                checked = restoreTabSessions,
                                onCheckedChange = { restoreTabSessions = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.VpnLock,
                                label = stringResource(R.string.ui_site_whitelists_profiles),
                                checked = restoreSavedSites,
                                onCheckedChange = { restoreSavedSites = it }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            BackupOptionRow(
                                icon = Icons.Rounded.Tune,
                                label = stringResource(R.string.ui_browser_themes_accessibility_settings),
                                checked = restoreSettings,
                                onCheckedChange = { restoreSettings = it }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreDialog = false
                        showRestorePicker = true
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.ui_choose_backup_file),
                        style = VelunaraText.button
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreDialog = false },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Text(
                        stringResource(R.string.ui_cancel),
                        style = VelunaraText.button
                    )
                }
            }
        )
    }


    if (showPasswordsDialog) {
        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
            onDismissRequest = { showPasswordsDialog = false },
            title = { Text("Passwords backup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Choose a password to protect the file. You will need the same password to import it. Velunara cannot recover it.",
                        style = VelunaraText.dialogBody,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    com.velunara.browser.ui.kit.TextField(
                        value = vaultPassword,
                        onValueChange = { vaultPassword = it },
                        label = { Text("Backup password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            VelunaraCredentialVault.init(context)
                            pendingVaultExport = VelunaraCredentialVault.exportWithPassword(vaultPassword)
                            showPasswordsDialog = false
                            vaultExportLauncher.launch("velunara_passwords_backup.json")
                        } catch (e: IllegalArgumentException) {
                            VelunaraToast.show(context, e.message ?: "Invalid password")
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) { Text("Export") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            if (vaultPassword.isBlank()) {
                                VelunaraToast.show(context, "Enter the backup password first")
                            } else {
                                showPasswordsDialog = false
                                vaultImportLauncher.launch(arrayOf("application/json", "*/*"))
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(44.dp)
                    ) { Text("Import file…") }
                    TextButton(
                        onClick = { showPasswordsDialog = false; vaultPassword = "" },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(44.dp)
                    ) { Text(stringResource(R.string.ui_cancel)) }
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "data_storage_settings", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.settings_cat_data_backup),
                    subtitle = stringResource(R.string.settings_cat_data_backup_desc),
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
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_backup_restore_json),
                    iconRes = com.velunara.browser.R.drawable.backup_filled,
                    cardId = "data_backup",
                    highlightIds = listOf(
                        "data_export_backup",
                        "data_restore_backup",
                        "data_export_bookmarks_saf",
                        "data_import_bookmarks_saf"
                    ),
                    targetHighlightId = targetHighlightItemId
                ) {
                    Text(
                        stringResource(R.string.ui_export_backups_directly_to_downloads),
                        style = VelunaraText.caption,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    com.velunara.browser.ui.containment.VelunaraGroup(rowCount = 3) { index, position ->
                        when (index) {
                            0 -> {
                                com.velunara.browser.ui.containment.VelunaraGroupRow(
                                    icon = Icons.Rounded.CloudUpload,
                                    title = stringResource(R.string.ui_backup_json),
                                    subtitle = "Bookmarks, reading list, history, shortcuts, tabs, site rules, settings, wallpapers & fonts",
                                    position = position,
                                    onClick = { showBackupDialog = true },
                                    trailing = {
                                        Button(
                                            onClick = { showBackupDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(stringResource(R.string.ui_backup_json))
                                        }
                                    }
                                )
                            }
                            1 -> {
                                com.velunara.browser.ui.containment.VelunaraGroupRow(
                                    icon = Icons.Rounded.Restore,
                                    title = stringResource(R.string.ui_restore_json),
                                    subtitle = "Restore browser profile from local JSON file",
                                    position = position,
                                    onClick = { showRestoreDialog = true },
                                    trailing = {
                                        FilledTonalButton(
                                            onClick = { showRestoreDialog = true },
                                            shape = RoundedCornerShape(50.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                contentColor = MaterialTheme.colorScheme.onSurface
                                            ),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(stringResource(R.string.ui_restore_json))
                                        }
                                    }
                                )
                            }
                            2 -> {
                                com.velunara.browser.ui.containment.VelunaraGroupRow(
                                    icon = Icons.Rounded.Key,
                                    title = "Passwords (encrypted)",
                                    subtitle = "Export or import saved passwords, protected by a password you choose",
                                    position = position,
                                    onClick = { showPasswordsDialog = true }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
        }

        if (showRestorePicker) {
            com.velunara.browser.compose.file.VelunaraFilePickerScreen(
                mimeTypes = arrayOf("application/json", "*/*"),
                onDismissRequest = { showRestorePicker = false },
                onFileSelected = { file ->
                    showRestorePicker = false
                    val uri = android.net.Uri.fromFile(file)
                    VelunaraBackupManager.restoreFromUri(
                        context,
                        uri,
                        restoreBookmarks,
                        restoreHistory,
                        restoreStartSites,
                        restoreTabSessions,
                        restoreSavedSites,
                        restoreSettings
                    )
                },
                onBrowseSystemFallback = {
                    showRestorePicker = false
                    systemRestoreLauncher.launch(arrayOf("application/json", "*/*"))
                }
            )
        }
    }
}

@Composable
private fun BackupOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.98f else 1f,
        animationSpec = VelunaraSpring.quick(),
        label = "BackupOptionRowScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = { onCheckedChange(!checked) }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .velunaraTouchFeedback(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            com.velunara.browser.ui.containment.VelunaraGroupIconBadge(
                icon = icon,
                variant = if (checked) com.velunara.browser.ui.containment.VelunaraBadgeVariant.PRIMARY else com.velunara.browser.ui.containment.VelunaraBadgeVariant.SURFACE_TONAL,
                size = 36.dp,
                iconSize = 18.dp,
                shape = RoundedCornerShape(10.dp)
            )
            Text(
                text = label,
                style = VelunaraText.rowTitle.copy(
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary
            )
        )
    }
}

