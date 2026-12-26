package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.compose.ai.AiProvider
import com.velunara.browser.compose.ai.VelunaraAiResearchEngine
import com.velunara.browser.compose.ai.ResearchMode
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import androidx.preference.PreferenceManager
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun VelunaraSummaryBoxDialog(
    pageTitle: String,
    pageUrl: String,
    pageContent: String,
    onAskQuestion: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var selectedProvider by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedProvider(context)) }
    var selectedModel by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedModel(context, selectedProvider)) }
    var apiKey by remember(selectedProvider) { mutableStateOf(VelunaraAiResearchEngine.getApiKey(context, selectedProvider)) }

    var isLoading by remember { mutableStateOf(true) }
    var summaryResult by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun generateSummary() {
        if (apiKey.isBlank()) {
            isLoading = false
            errorMessage = "Please set an API key for ${selectedProvider.displayName} in Velunara AI Settings."
            return
        }
        isLoading = true
        errorMessage = null
        summaryResult = null

        VelunaraAiResearchEngine.performResearch(
            context = context,
            pageTitle = pageTitle,
            pageUrl = pageUrl,
            pageTextContent = pageContent,
            mode = ResearchMode.SUMMARY,
            customPrompt = ""
        ) { result ->
            isLoading = false
            result.onSuccess { text ->
                summaryResult = text
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "Summary request failed."
            }
        }
    }

    LaunchedEffect(Unit) {
        generateSummary()
    }

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val sp = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val dialogShape = MaterialTheme.shapes.extraLarge

    com.velunara.browser.ui.containment.VelunaraDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 480.dp),
        shape = dialogShape
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
                    // Expressive Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = ExpressiveButtonShape,
                                color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.primaryContainer,
                                border = null,
                                modifier = Modifier
                                    .size(40.dp)
                                    .then(if (isGlass) Modifier.liquidGlassChrome(ExpressiveButtonShape, enabled = true, sheenIntensity = 0.5f, pressFx = true) else Modifier)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isGlass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.ui_page_summary),
                                style = VelunaraText.dialogTitle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "${selectedProvider.displayName} • $selectedModel",
                                style = VelunaraText.badge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.ui_ai_settings), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_close))
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Scrollable Summary Content Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 320.dp)
                ) {
                    if (isLoading) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(
                                size = 40.dp
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                stringResource(R.string.ui_generating_summary),
                                style = VelunaraText.dialogBody,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else if (errorMessage != null) {
                        val errorCardShape = RoundedCornerShape(16.dp)
                        Surface(
                            shape = errorCardShape,
                            color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isGlass) Modifier.liquidGlassChrome(
                                        errorCardShape, enabled = true, sheenIntensity = sheen,
                                        tintColor = MaterialTheme.colorScheme.errorContainer
                                    ) else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                    Text(stringResource(R.string.ui_summary_failed), style = VelunaraText.cardTitle, color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                                Text(errorMessage!!, style = VelunaraText.cardBody, color = MaterialTheme.colorScheme.onErrorContainer)
                                androidx.compose.foundation.layout.FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { generateSummary() },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.ui_retry), style = VelunaraText.button, maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = onOpenSettings,
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            stringResource(R.string.ui_configure_key),
                                            style = VelunaraText.button,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    } else if (summaryResult != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                        ) {
                            VelunaraMarkdownText(markdown = summaryResult!!)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Bottom Action Controls: Copy, Share & Ask Question Primary Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            enabled = summaryResult != null,
                            onClick = {
                                summaryResult?.let { text ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Page Summary", text))
                                    com.velunara.browser.view.VelunaraToast.show(context, "Summary copied to clipboard")
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.ui_copy_summary), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        IconButton(
                            enabled = summaryResult != null,
                            onClick = {
                                summaryResult?.let { text ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "Summary: $pageTitle")
                                        putExtra(Intent.EXTRA_TEXT, "$pageTitle\n$pageUrl\n\nSummary:\n$text")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Summary"))
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.ui_share_summary), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    // Primary Expressive "Ask Question" Button at last
                    Button(
                        onClick = onAskQuestion,
                        shape = RoundedCornerShape(50.dp),
                        modifier = if (isGlass) Modifier.liquidGlassChrome(RoundedCornerShape(50.dp), enabled = true, sheenIntensity = 0.65f, pressFx = true) else Modifier,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp), glass = false
                    ) {
                        Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ui_ask_question), style = VelunaraText.button)
                    }
                }
            }
    }
}
