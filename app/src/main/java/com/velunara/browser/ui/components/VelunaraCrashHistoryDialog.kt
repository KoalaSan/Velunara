package com.velunara.browser.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.velunara.browser.R
import com.velunara.browser.logger.VelunaraAppLogger

/** Read-only review of the exact sanitized summaries that can be shared. */
@Composable
fun VelunaraCrashHistoryDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf(VelunaraAppLogger.getCrashHistory(context)) }
    var confirmErase by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ui_crash_history)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.ui_crash_history_desc), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.ui_crash_report_privacy), style = MaterialTheme.typography.bodySmall)
                if (entries.isEmpty()) {
                    Text(stringResource(R.string.ui_crash_history_empty))
                }
                entries.forEach { summary ->
                    HorizontalDivider()
                    SelectionContainer {
                        Text(summary, style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(onClick = { VelunaraAppLogger.openGitHubCrashIssue(context, summary) }) {
                        Text(stringResource(R.string.ui_report_on_github))
                    }
                }
                if (entries.isNotEmpty()) {
                    HorizontalDivider()
                    TextButton(onClick = { VelunaraAppLogger.shareLogsZip(context, entries) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.ui_export_reviewed_crash_zip))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_close)) }
        },
        dismissButton = {
            TextButton(onClick = { confirmErase = true }) { Text(stringResource(R.string.ui_clear_crash_history)) }
        }
    )
    if (confirmErase) {
        AlertDialog(
            onDismissRequest = { confirmErase = false },
            title = { Text(stringResource(R.string.ui_clear_crash_history)) },
            text = { Text(stringResource(R.string.ui_clear_crash_history_desc)) },
            confirmButton = {
                TextButton(onClick = {
                    VelunaraAppLogger.eraseCrashHistory(context)
                    entries = VelunaraAppLogger.getCrashHistory(context)
                    confirmErase = false
                }) { Text(stringResource(R.string.ui_clear_crash_history)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmErase = false }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}
