package com.velunara.browser.compose.settings.screens

import com.velunara.browser.ui.theme.VelunaraText

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ButtonDefaults
import com.velunara.browser.ui.kit.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.R
import com.velunara.browser.compose.ai.AiProvider
import com.velunara.browser.compose.ai.VelunaraAiResearchEngine
import com.velunara.browser.compose.ai.VelunaraAiUsageTracker
import com.velunara.browser.compose.ai.ResearchMode
import com.velunara.browser.compose.ai.ondevice.VelunaraOnDeviceModelManager
import com.velunara.browser.compose.settings.viewmodel.SearchHomeSettingsViewModel
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.scrollMotionBlur
import com.velunara.browser.ui.containment.VelunaraBadgeVariant
import com.velunara.browser.ui.containment.VelunaraFilterChip
import androidx.compose.material.icons.rounded.Check
import com.velunara.browser.ui.containment.VelunaraGroup
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.VelunaraGroupRow
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.VelunaraSettingsToggleRow
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraContainmentShape
import com.velunara.browser.ui.containment.velunaraFilledTextFieldColors
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.containment.rememberVelunaraGroupShape
import com.velunara.browser.ui.glass.rememberGlassSheen
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.TextButton
import com.velunara.browser.ui.kit.TextField

private const val ENDPOINT_OLLAMA = "http://localhost:11434/v1"
private const val ENDPOINT_LM_STUDIO = "http://localhost:1234/v1"
private const val ENDPOINT_LLAMA_CPP = "http://localhost:8080/v1"

@Composable
fun ApiIntegrationsSettingsScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null
) {
    ApiIntegrationsSettingsScreenContent(
        onNavigateBack = onNavigateBack,
        modifier = modifier,
        targetHighlightItemId = targetHighlightItemId
    )
}

/**
 * One Velunara containment block: the same grouped surface the rest of Settings uses (group position
 * corners, live liquid glass, press-free), with a Velunara icon badge + title header and free content below.
 * Stack several of them inside a [VelunaraGroup] and the corners join up like a single connected card.
 */
@Composable
private fun HubBlock(
    position: VelunaraGroupPosition,
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    variant: VelunaraBadgeVariant = VelunaraBadgeVariant.PRIMARY,
    content: @Composable () -> Unit,
) {
    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheen = rememberGlassSheen(isGlass)
    val shape = rememberVelunaraGroupShape(position)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = velunaraGroupSurfaceColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassChrome(shape = shape, enabled = isGlass, sheenIntensity = sheen),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VelunaraGroupIconBadge(icon = icon, variant = variant)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = VelunaraText.rowTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = VelunaraText.rowSubtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            content()
        }
    }
}

// Tonal inline note inside a block (warnings, success, help text). Always readable on glass or solid.
@Composable
private fun HubNote(
    icon: ImageVector,
    text: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = velunaraContainmentShape(16.dp),
        color = container,
        contentColor = content,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text, style = VelunaraText.cardBody, color = content)
        }
    }
}

// Selectable chip with the Velunara check mark on the selected one.
@Composable
private fun HubChip(selected: Boolean, onClick: () -> Unit, label: @Composable () -> Unit) {
    VelunaraFilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        leadingIcon = if (selected) {
            { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
        } else null,
    )
}

@Composable
private fun hubFieldColors() = velunaraFilledTextFieldColors(
    container = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
        alpha = if (isLiquidGlassEnabled("sp_liquid_glass_containments")) 0.6f else 1f
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApiIntegrationsSettingsScreenContent(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    targetHighlightItemId: String? = null
) {
    val context = LocalContext.current
    var selectedProvider by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedProvider(context)) }
    var currentKey by remember(selectedProvider) { mutableStateOf(VelunaraAiResearchEngine.getApiKey(context, selectedProvider)) }
    var selectedModel by remember(selectedProvider) { mutableStateOf(VelunaraAiResearchEngine.getSelectedModel(context, selectedProvider)) }
    var customEndpoint by remember { mutableStateOf(VelunaraAiResearchEngine.getCustomEndpoint(context)) }
    var customModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetchingModels by remember { mutableStateOf(false) }
    var isKeyVisible by remember { mutableStateOf(false) }
    var testResultMsg by remember { mutableStateOf<String?>(null) }
    var showCustomAiGuide by remember { mutableStateOf(false) }
    var isTestingKey by remember { mutableStateOf(false) }
    var autoPageContext by remember { mutableStateOf(VelunaraAiResearchEngine.isAutoPageContextEnabled(context)) }
    var generateSuggestions by remember { mutableStateOf(VelunaraAiResearchEngine.isGeneratePageSuggestionsEnabled(context)) }
    var customVisionRevision by remember { mutableIntStateOf(0) }
    var todayTokens by remember { mutableLongStateOf(VelunaraAiUsageTracker.getTodayTokens(context)) }
    var monthTokens by remember { mutableLongStateOf(VelunaraAiUsageTracker.getMonthTokens(context)) }

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val actionShape = velunaraContainmentShape(14.dp)
    val isCustom = selectedProvider == AiProvider.CUSTOM
    val isOnDevice = selectedProvider == AiProvider.LOCAL_ON_DEVICE

    Box(modifier = modifier.fillMaxSize()) {
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "api_integrations_settings", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = stringResource(R.string.settings_cat_api),
                    subtitle = stringResource(R.string.screen_api_subtitle),
                    onBack = onNavigateBack
                )
            }
        ) { topInset ->

            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .scrollMotionBlur(scrollState)
                    .verticalScroll(scrollState, flingBehavior = com.velunara.browser.ui.theme.layout.velunaraFlingBehavior())
                    .padding(start = 16.dp, end = 16.dp, top = topInset + 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Providers, keys, endpoints, models
                VelunaraSettingsSection(
                    title = stringResource(R.string.ui_velunara_ai_api_keys_hub),
                    cardId = "ai_provider",
                    highlightIds = listOf("ai_api_key", "ai_model_selection"),
                    targetHighlightId = targetHighlightItemId,
                    onInfoClick = if (isCustom) ({ showCustomAiGuide = true }) else null,
                ) {
                    // Each block is one connected containment row; the list drives group corner positions.
                    val blocks = buildList<@Composable (VelunaraGroupPosition) -> Unit> {
                        // Provider picker
                        add { pos ->
                            HubBlock(
                                position = pos,
                                icon = Icons.Rounded.AutoAwesome,
                                title = stringResource(R.string.ui_active_ai_provider).trimEnd(':'),
                                subtitle = stringResource(R.string.ui_configure_ai_providers_api_keys),
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AiProvider.entries.forEach { provider ->
                                        HubChip(
                                            selected = selectedProvider == provider,
                                            onClick = {
                                                selectedProvider = provider
                                                VelunaraAiResearchEngine.setSelectedProvider(context, provider)
                                                currentKey = VelunaraAiResearchEngine.getApiKey(context, provider)
                                                selectedModel = VelunaraAiResearchEngine.getSelectedModel(context, provider)
                                                testResultMsg = null
                                            },
                                            label = { Text(provider.displayName, maxLines = 1) },
                                        )
                                    }
                                }
                            }
                        }

                        // Custom / LAN endpoint
                        if (isCustom) {
                            add { pos ->
                                HubBlock(
                                    position = pos,
                                    icon = Icons.Rounded.CloudQueue,
                                    title = stringResource(R.string.aq_local_lan_endpoint),
                                    subtitle = stringResource(R.string.aq_openai_compatible_server_on_this_phone_or_your_n),
                                    variant = VelunaraBadgeVariant.SECONDARY,
                                ) {
                                    Text(
                                        stringResource(R.string.aq_local_server_presets),
                                        style = VelunaraText.sectionHeader,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(
                                            ENDPOINT_OLLAMA to stringResource(R.string.ui_velunara_ai_preset_ollama),
                                            ENDPOINT_LM_STUDIO to stringResource(R.string.ui_velunara_ai_preset_lmstudio),
                                            ENDPOINT_LLAMA_CPP to stringResource(R.string.ui_velunara_ai_preset_llamacpp),
                                        ).forEach { (url, name) ->
                                            HubChip(
                                                selected = customEndpoint == url,
                                                onClick = {
                                                    customEndpoint = url
                                                    VelunaraAiResearchEngine.setCustomEndpoint(context, url)
                                                    testResultMsg = null
                                                },
                                                label = { Text(name, maxLines = 1) },
                                            )
                                        }
                                    }
                                    TextField(
                                        value = customEndpoint,
                                        onValueChange = { newEndpoint ->
                                            customEndpoint = newEndpoint
                                            VelunaraAiResearchEngine.setCustomEndpoint(context, newEndpoint)
                                            testResultMsg = null
                                        },
                                        label = { Text(stringResource(R.string.aq_endpoint_url), maxLines = 1) },
                                        placeholder = { Text("http://192.168.1.50:11434/v1", maxLines = 1) },
                                        singleLine = true,
                                        leadingIcon = { Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        colors = hubFieldColors(),
                                        glass = false,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (VelunaraAiResearchEngine.isLocalEndpoint(context)) {
                                        HubNote(
                                            icon = Icons.Rounded.CheckCircle,
                                            text = stringResource(R.string.ui_velunara_ai_local_no_key_needed),
                                            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                            // Termux + Ollama help
                            add { pos ->
                                HubBlock(
                                    position = pos,
                                    icon = Icons.Rounded.Terminal,
                                    title = stringResource(R.string.ui_velunara_ai_termux_help_title),
                                    variant = VelunaraBadgeVariant.TERTIARY,
                                ) {
                                    Text(
                                        stringResource(R.string.ui_velunara_ai_termux_help_body),
                                        style = VelunaraText.cardBody,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // On-device Gemma model manager
                        if (isOnDevice) {
                            add { pos ->
                                val memStats = remember { VelunaraOnDeviceModelManager.getMemoryStats(context) }
                                val freeMb = memStats.availMemBytes / (1024 * 1024)
                                val hasModel = remember { VelunaraOnDeviceModelManager.getModelFile(context) != null }
                                HubBlock(
                                    position = pos,
                                    icon = Icons.Rounded.Memory,
                                    title = stringResource(R.string.ui_velunara_ai_ondevice_model_manager),
                                    subtitle = stringResource(R.string.aq_runs_fully_offline_on_this_phone),
                                    variant = VelunaraBadgeVariant.TERTIARY,
                                ) {
                                    if (!memStats.hasSufficientRam) {
                                        HubNote(
                                            icon = Icons.Rounded.WarningAmber,
                                            text = stringResource(R.string.ui_velunara_ai_ondevice_ram_warning, "$freeMb MB"),
                                            container = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                            content = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    } else {
                                        HubNote(
                                            icon = Icons.Rounded.CheckCircle,
                                            text = stringResource(R.string.ui_velunara_ai_ondevice_ram_ok, "$freeMb MB"),
                                            container = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                    HubNote(
                                        icon = if (hasModel) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        text = if (hasModel) stringResource(R.string.aq_model_loaded_ready_for_offline_inference) else stringResource(R.string.aq_no_model_file_found_on_device),
                                        container = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
                                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        // API key (not needed for on-device inference)
                        if (!isOnDevice) {
                            add { pos ->
                                HubBlock(
                                    position = pos,
                                    icon = Icons.Rounded.VpnKey,
                                    title = if (isCustom) "API Key" else "${selectedProvider.displayName} API Key",
                                    subtitle = if (isCustom) stringResource(R.string.aq_optional_for_local_ai) else stringResource(R.string.aq_stored_on_this_device_only),
                                    variant = VelunaraBadgeVariant.SECONDARY,
                                ) {
                                    TextField(
                                        value = currentKey,
                                        onValueChange = { newKey ->
                                            currentKey = newKey
                                            VelunaraAiResearchEngine.setApiKey(context, selectedProvider, newKey)
                                            testResultMsg = null
                                        },
                                        label = { Text(if (isCustom) stringResource(R.string.aq_api_key_optional) else "${selectedProvider.displayName} API Key", maxLines = 1) },
                                        placeholder = { Text(if (isCustom) stringResource(R.string.aq_leave_blank_if_not_required) else stringResource(R.string.aq_paste_your_key), maxLines = 1) },
                                        singleLine = true,
                                        visualTransformation = if (isKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { isKeyVisible = !isKeyVisible }) {
                                                    Icon(
                                                        if (isKeyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                        contentDescription = stringResource(R.string.ui_toggle_visibility)
                                                    )
                                                }
                                                if (currentKey.isNotBlank()) {
                                                    IconButton(onClick = {
                                                        currentKey = ""
                                                        VelunaraAiResearchEngine.setApiKey(context, selectedProvider, "")
                                                        testResultMsg = null
                                                    }) {
                                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_clear_key))
                                                    }
                                                }
                                            }
                                        },
                                        colors = hubFieldColors(),
                                        glass = false,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (selectedProvider.keyUrl.isNotBlank()) {
                                        FilledTonalButton(
                                            onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedProvider.keyUrl)))
                                                }
                                            },
                                            shape = actionShape,
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isGlass) 0.65f else 1f)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            glass = false,
                                        ) {
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.aq_get_api_key), style = VelunaraText.button, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        // Connection test + model discovery
                        add { pos ->
                            HubBlock(
                                position = pos,
                                icon = Icons.Rounded.NetworkCheck,
                                title = stringResource(R.string.ui_test_connection),
                                subtitle = "Check that ${selectedProvider.displayName} responds",
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isCustom) {
                                        FilledTonalButton(
                                            enabled = customEndpoint.isNotBlank() && !isFetchingModels,
                                            onClick = {
                                                isFetchingModels = true
                                                testResultMsg = "Fetching models from endpoint..."
                                                VelunaraAiResearchEngine.fetchCustomModels(context) { res ->
                                                    isFetchingModels = false
                                                    res.onSuccess { fetched ->
                                                        if (fetched.isNotEmpty()) {
                                                            customModels = fetched
                                                            testResultMsg = "✓ Found ${fetched.size} model(s)"
                                                        } else {
                                                            testResultMsg = "Reachable, but no models found. Enter model name manually."
                                                        }
                                                    }.onFailure { err ->
                                                        testResultMsg = "✗ Fetch failed: ${err.message}"
                                                    }
                                                }
                                            },
                                            shape = actionShape,
                                            modifier = Modifier.weight(1f),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (isGlass) 0.65f else 1f)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            glass = false,
                                        ) {
                                            if (isFetchingModels) {
                                                com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 16.dp)
                                            } else {
                                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                stringResource(R.string.ui_fetch_models),
                                                style = VelunaraText.button,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    FilledTonalButton(
                                        // On-device and local endpoints don't need a key, so they're always testable.
                                        enabled = (currentKey.isNotBlank() || isCustom || isOnDevice) && !isTestingKey,
                                        onClick = {
                                            isTestingKey = true
                                            testResultMsg = "Testing connection..."
                                            VelunaraAiResearchEngine.performResearch(
                                                context = context,
                                                pageTitle = "Test Page",
                                                pageUrl = "https://velunara.browser/test",
                                                pageTextContent = "Velunara Browser API key verification test",
                                                mode = ResearchMode.CUSTOM,
                                                customPrompt = "Respond with 'OK' if API key is working cleanly.",
                                                onResult = { res ->
                                                    isTestingKey = false
                                                    testResultMsg = if (res.isSuccess) "✓ AI Verified & Connected!" else "✗ Connection Failed: ${res.exceptionOrNull()?.message ?: "Connection Error"}"
                                                }
                                            )
                                        },
                                        shape = actionShape,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isGlass) 0.75f else 1f),
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        glass = false,
                                    ) {
                                        if (isTestingKey) {
                                            com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(size = 16.dp)
                                        } else {
                                            Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            stringResource(R.string.ui_test_connection),
                                            style = VelunaraText.button,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                testResultMsg?.let { msg ->
                                    val ok = msg.startsWith("✓")
                                    val failed = msg.startsWith("✗")
                                    HubNote(
                                        icon = when {
                                            ok -> Icons.Rounded.CheckCircle
                                            failed -> Icons.Rounded.ErrorOutline
                                            else -> Icons.Rounded.NetworkCheck
                                        },
                                        text = msg.removePrefix("✓").removePrefix("✗").trim(),
                                        container = when {
                                            ok -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                            failed -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                                        },
                                        content = when {
                                            ok -> MaterialTheme.colorScheme.onPrimaryContainer
                                            failed -> MaterialTheme.colorScheme.onErrorContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }

                        // Preferred model
                        add { pos ->
                            HubBlock(
                                position = pos,
                                icon = Icons.Rounded.Memory,
                                title = stringResource(R.string.ui_preferred_model, selectedProvider.displayName).trimEnd(':'),
                                variant = VelunaraBadgeVariant.TERTIARY,
                            ) {
                                if (isCustom) {
                                    TextField(
                                        value = selectedModel,
                                        onValueChange = { newModel ->
                                            selectedModel = newModel
                                            VelunaraAiResearchEngine.setSelectedModel(context, selectedProvider, newModel)
                                        },
                                        label = { Text(stringResource(R.string.ui_custom_model_id_name), maxLines = 1) },
                                        placeholder = { Text(stringResource(R.string.ui_e_g_llama3_latest_deepseek), maxLines = 1) },
                                        singleLine = true,
                                        leadingIcon = { Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                        colors = hubFieldColors(),
                                        glass = false,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                val modelChoices = if (isCustom) customModels else selectedProvider.availableModels
                                if (modelChoices.isNotEmpty()) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        modelChoices.forEach { model ->
                                            HubChip(
                                                selected = selectedModel == model,
                                                onClick = {
                                                    selectedModel = model
                                                    VelunaraAiResearchEngine.setSelectedModel(context, selectedProvider, model)
                                                },
                                                label = { Text(model, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isCustom) {
                            val customVisionChecked = remember(selectedModel, customVisionRevision) {
                                VelunaraAiResearchEngine.isVisionSupported(context, AiProvider.CUSTOM, selectedModel)
                            }
                            add { pos ->
                                VelunaraSettingsToggleRow(
                                    title = stringResource(R.string.ui_velunara_ai_custom_model_vision_title),
                                    subtitle = stringResource(R.string.ui_velunara_ai_custom_model_vision_desc),
                                    icon = Icons.Rounded.Image,
                                    checked = customVisionChecked,
                                    enabled = selectedModel.isNotBlank(),
                                    position = pos,
                                    onCheckedChange = { enabled ->
                                        VelunaraAiResearchEngine.setCustomModelVisionOverride(context, selectedModel, enabled)
                                        customVisionRevision++
                                    }
                                )
                            }
                        }
                    }

                    VelunaraGroup(rowCount = blocks.size) { index, position -> blocks[index](position) }
                }

                // 2. Page context toggles
                VelunaraSettingsSection(title = stringResource(R.string.aq_page_context_intelligence)) {
                    VelunaraGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> VelunaraSettingsToggleRow(
                                title = stringResource(R.string.ui_velunara_ai_setting_auto_page_context),
                                subtitle = stringResource(R.string.ui_velunara_ai_setting_auto_page_context_desc),
                                icon = Icons.Rounded.Description,
                                checked = autoPageContext,
                                position = position,
                                onCheckedChange = {
                                    autoPageContext = it
                                    VelunaraAiResearchEngine.setAutoPageContextEnabled(context, it)
                                }
                            )
                            else -> VelunaraSettingsToggleRow(
                                title = stringResource(R.string.ui_velunara_ai_setting_generate_suggestions),
                                subtitle = stringResource(R.string.ui_velunara_ai_setting_generate_suggestions_desc),
                                icon = Icons.Rounded.Lightbulb,
                                checked = generateSuggestions,
                                position = position,
                                onCheckedChange = {
                                    generateSuggestions = it
                                    VelunaraAiResearchEngine.setGeneratePageSuggestionsEnabled(context, it)
                                }
                            )
                        }
                    }
                }

                // 3. Token usage
                VelunaraSettingsSection(title = stringResource(R.string.ui_velunara_ai_usage_title)) {
                    VelunaraGroup(rowCount = 2) { index, position ->
                        when (index) {
                            0 -> HubBlock(
                                position = position,
                                icon = Icons.Rounded.DataUsage,
                                title = stringResource(R.string.ui_velunara_ai_usage_today, todayTokens.toString()),
                                subtitle = stringResource(R.string.ui_velunara_ai_usage_month, monthTokens.toString()),
                                variant = VelunaraBadgeVariant.SECONDARY,
                            ) {}
                            else -> VelunaraGroupRow(
                                icon = Icons.Rounded.DeleteSweep,
                                title = stringResource(R.string.ui_velunara_ai_usage_reset),
                                position = position,
                                onClick = {
                                    VelunaraAiUsageTracker.resetUsage(context)
                                    todayTokens = 0L
                                    monthTokens = 0L
                                },
                                iconContainer = MaterialTheme.colorScheme.errorContainer,
                                iconTint = MaterialTheme.colorScheme.onErrorContainer,
                                trailing = {},
                            )
                        }
                    }
                }

                Spacer(Modifier.navigationBarsPadding().height(24.dp))
            }
        }
    }

    if (showCustomAiGuide) {
        com.velunara.browser.ui.containment.VelunaraMaterialAlertDialog(
            onDismissRequest = { showCustomAiGuide = false },
            title = { Text(stringResource(R.string.ui_connect_any_openai_compatible_ai)) },
            text = { Text(stringResource(R.string.ui_1_choose_custom_ai_2)) },
            confirmButton = { TextButton(onClick = { showCustomAiGuide = false }) { Text(stringResource(R.string.ui_got_it)) } }
        )
    }
}
