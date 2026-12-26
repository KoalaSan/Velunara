package com.velunara.browser.passwords

import androidx.activity.ComponentActivity
import com.velunara.browser.ui.theme.VelunaraText
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator
import com.velunara.browser.compose.file.VelunaraFilePickerBridge
import com.velunara.browser.ui.containment.VelunaraBadgeVariant
import com.velunara.browser.ui.containment.VelunaraGroup
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupNavigationRow
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.VelunaraSectionLabel
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.containment.velunaraGroupShape
import com.velunara.browser.view.VelunaraToast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraPasswordImportSheet(
    activity: ComponentActivity,
    onImportComplete: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isImporting by remember { mutableStateOf(false) }

    fun processFile(file: File, parserType: String) {
        isImporting = true
        coroutineScope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    file.readText(Charsets.UTF_8)
                }
                var batchResult = BatchImportResult(0, 0, 0)
                when (parserType) {
                    "CHROME" -> {
                        val creds = VelunaraCredentialImporter.importFromChromeCsv(content)
                        batchResult = withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(creds) }
                    }
                    "FIREFOX" -> {
                        val creds = VelunaraCredentialImporter.importFromFirefoxCsv(content)
                        batchResult = withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(creds) }
                    }
                    "BITWARDEN" -> {
                        val creds = VelunaraCredentialImporter.importFromBitwardenJson(content)
                        batchResult = withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(creds) }
                    }
                    "ONE_PASSWORD" -> {
                        val creds = VelunaraCredentialImporter.importFromOnePasswordCsv(content)
                        batchResult = withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(creds) }
                    }
                    "DASHLANE" -> {
                        val creds = VelunaraCredentialImporter.importFromDashlaneCsv(content)
                        batchResult = withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(creds) }
                    }
                    "VELUNARA_JSON" -> {
                        val type = object : TypeToken<List<VelunaraCredential>>() {}.type
                        val list: List<VelunaraCredential>? = try {
                            Gson().fromJson(content, type)
                        } catch (e: Exception) {
                            null
                        }
                        batchResult = if (!list.isNullOrEmpty()) {
                            withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(list) }
                        } else {
                            BatchImportResult(0, 0, 0)
                        }
                    }
                    "VELUNARA_ENC" -> {
                        val count = if (VelunaraCredentialVault.isPasswordBackup(content)) {
                            val pw = withContext(Dispatchers.Main) { VelunaraBackupPasswordPrompt.ask(activity) }
                                ?: throw IllegalStateException("Import cancelled")
                            withContext(Dispatchers.IO) { VelunaraCredentialVault.importWithPasswordOrThrow(content, pw) }
                        } else {
                            withContext(Dispatchers.IO) { VelunaraCredentialVault.importEncryptedOrThrow(content) }
                        }
                        batchResult = BatchImportResult(count, 0, 0)
                    }
                    else -> {
                        val detected = VelunaraCredentialImporter.detectAndImport(file.name, content)
                        if (detected.errorMessage != null) {
                            throw IllegalStateException(detected.errorMessage)
                        }
                        batchResult = if (detected.directImportCount > 0) {
                            BatchImportResult(detected.directImportCount, 0, 0)
                        } else {
                            withContext(Dispatchers.IO) { VelunaraCredentialVault.importBatch(detected.credentials) }
                        }
                    }
                }
                withContext(Dispatchers.Main) {
                    isImporting = false
                    val msg = "${batchResult.imported} imported, ${batchResult.duplicates} duplicates, ${batchResult.skipped} skipped"
                    VelunaraToast.show(activity, msg)
                    onImportComplete(batchResult.imported)
                    onDismiss()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isImporting = false
                    VelunaraToast.show(activity, "Failed to import: ${e.message}")
                }
            }
        }
    }

    fun pickFile(sourceType: String, mimeTypes: Array<String>) {
        VelunaraFilePickerBridge.showFilePicker(
            activity = activity,
            mimeTypes = mimeTypes,
            asModalDialog = true,
            onFileSelected = { file -> processFile(file, sourceType) },
            onDismiss = {}
        )
    }

    val csvMimes = arrayOf("text/csv", "text/plain", "application/csv")
    val jsonMimes = arrayOf("application/json", "text/plain")
    val anyMimes = arrayOf("*/*", "application/octet-stream", "text/plain")

    val otherSources = listOf(
        ImportSource(Icons.Rounded.Key, "Google Chrome / Chromium", "CSV export (*.csv)", VelunaraBadgeVariant.PRIMARY, "CHROME", csvMimes),
        ImportSource(Icons.Rounded.Public, "Mozilla Firefox", "CSV export (*.csv)", VelunaraBadgeVariant.SECONDARY, "FIREFOX", csvMimes),
        ImportSource(Icons.Rounded.Shield, "Bitwarden", "JSON export (*.json)", VelunaraBadgeVariant.TERTIARY, "BITWARDEN", jsonMimes),
        ImportSource(Icons.Rounded.Lock, "1Password", "CSV export (*.csv)", VelunaraBadgeVariant.PRIMARY, "ONE_PASSWORD", csvMimes),
        ImportSource(Icons.Rounded.VpnKey, "Dashlane", "CSV export (*.csv)", VelunaraBadgeVariant.SECONDARY, "DASHLANE", csvMimes),
    )
    val velunaraSources = listOf(
        ImportSource(Icons.Rounded.Backup, "Velunara Vault Backup", "Velunara backup JSON (*.json)", VelunaraBadgeVariant.PRIMARY, "VELUNARA_JSON", jsonMimes),
        ImportSource(Icons.Rounded.EnhancedEncryption, "Encrypted Velunara Vault", "Velunara backup (*.velunara), password asked if needed", VelunaraBadgeVariant.TERTIARY, "VELUNARA_ENC", anyMimes),
    )

    VelunaraSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                VelunaraGroupIconBadge(
                    icon = Icons.Rounded.FileDownload,
                    variant = VelunaraBadgeVariant.PRIMARY,
                    size = 48.dp,
                    iconSize = 24.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Import Passwords",
                        style = VelunaraText.sheetTitle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Pick a source format, then choose the file with Velunara File Picker",
                        style = VelunaraText.pageSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (isImporting) {
                Surface(
                    shape = velunaraGroupShape(VelunaraGroupPosition.SINGLE),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        VelunaraContainedLoadingIndicator()
                        Text(
                            text = "Importing passwords...",
                            style = VelunaraText.cardBody,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column {
                    VelunaraSectionLabel("Browsers & password managers")
                    ImportSourceGroup(otherSources, ::pickFile)
                }
                Column {
                    VelunaraSectionLabel("Velunara backups")
                    ImportSourceGroup(velunaraSources, ::pickFile)
                }
            }
        }
    }
}

private data class ImportSource(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val variant: VelunaraBadgeVariant,
    val type: String,
    val mimeTypes: Array<String>
)

@Composable
private fun ImportSourceGroup(
    sources: List<ImportSource>,
    onPick: (String, Array<String>) -> Unit
) {
    VelunaraGroup(rowCount = sources.size) { index, position ->
        val source = sources[index]
        VelunaraGroupNavigationRow(
            title = source.title,
            subtitle = source.subtitle,
            position = position,
            variant = source.variant,
            leadingIcon = {
                Icon(source.icon, contentDescription = null, modifier = Modifier.size(22.dp))
            },
            onClick = { onPick(source.type, source.mimeTypes) }
        )
    }
}
