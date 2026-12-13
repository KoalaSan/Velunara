package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.containment.liquidGlassChrome
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.Card
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.VelunaraText
import com.velunara.browser.compose.ai.AiProvider
import com.velunara.browser.compose.ai.VelunaraAiResearchEngine
import com.velunara.browser.compose.ai.ResearchMode
import com.velunara.browser.unit.VelunaraBrowserUtils
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import androidx.compose.ui.graphics.vector.ImageVector
import com.velunara.browser.ui.containment.VelunaraGroup
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupListRow
import com.velunara.browser.ui.containment.VelunaraGroupPosition
import com.velunara.browser.ui.containment.VelunaraHeroCard
import com.velunara.browser.ui.containment.VelunaraSectionLabel
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.VelunaraStatusHeroCard
import com.velunara.browser.ui.containment.velunaraGroupShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraAiResearchSheet(
    pageTitle: String,
    pageUrl: String,
    pageContent: String,
    initialMode: ResearchMode = ResearchMode.SUMMARY,
    autoStart: Boolean = false,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()

    var selectedProvider by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedProvider(context)) }
    var selectedModel by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedModel(context, selectedProvider)) }
    var apiKey by remember(selectedProvider) { mutableStateOf(VelunaraAiResearchEngine.getApiKey(context, selectedProvider)) }
    var customEndpoint by remember { mutableStateOf(VelunaraAiResearchEngine.getCustomEndpoint(context)) }
    var showApiKeyConfig by remember { mutableStateOf(apiKey.isBlank() && selectedProvider != AiProvider.CUSTOM) }

    var selectedMode by remember { mutableStateOf(initialMode) }
    var customPromptText by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var responseResult by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun runResearch(mode: ResearchMode, prompt: String) {
        if (apiKey.isBlank() && selectedProvider != AiProvider.CUSTOM) {
            showApiKeyConfig = true
            com.velunara.browser.view.VelunaraToast.show(context, "Please configure an API Key first")
            return
        }
        focusManager.clearFocus()
        isLoading = true
        errorMessage = null
        responseResult = null

        VelunaraAiResearchEngine.performResearch(
            context = context,
            pageTitle = pageTitle,
            pageUrl = pageUrl,
            pageTextContent = pageContent,
            mode = mode,
            customPrompt = prompt
        ) { result ->
            isLoading = false
            result.onSuccess { text ->
                responseResult = text
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "AI Research request failed."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (autoStart && apiKey.isNotBlank() && !isLoading && responseResult == null) {
            runResearch(selectedMode, customPromptText)
        }
    }

    var providerMenuExpanded by remember { mutableStateOf(false) }
    var modelMenuExpanded by remember { mutableStateOf(false) }

    val domainName = remember(pageUrl) {
        try {
            val uri = Uri.parse(pageUrl)
            val host = uri.host
            if (!host.isNullOrBlank()) host else pageUrl
        } catch (e: Exception) { pageUrl }
    }

    val isKeyMissing = apiKey.isBlank() && selectedProvider != AiProvider.CUSTOM
    val isCustomProvider = selectedProvider == AiProvider.CUSTOM

    fun openAiHub() {
        onDismiss()
        val browserActivity = context as? com.velunara.browser.activity.MainActivity
        if (browserActivity != null) {
            browserActivity.openApiIntegrationsHub()
        } else {
            val intent = Intent(context, com.velunara.browser.activity.SettingsActivity::class.java).apply {
                putExtra(
                    com.velunara.browser.activity.SettingsActivity.EXTRA_SETTINGS_CATEGORY,
                    com.velunara.browser.compose.settings.SettingsCategory.API_INTEGRATIONS.name
                )
            }
            context.startActivity(intent)
        }
    }

    val modeOptions = listOf(
        AiModeOption(ResearchMode.SUMMARY, Icons.Rounded.Summarize, stringResource(R.string.ui_summary), "Key points and conclusions at a glance"),
        AiModeOption(ResearchMode.DEEP_RESEARCH, Icons.Rounded.Analytics, stringResource(R.string.ui_deep_research), "Arguments, data points and core insights"),
        AiModeOption(ResearchMode.KEY_QA, Icons.Rounded.QuestionAnswer, stringResource(R.string.ui_key_q_a), "The questions this page actually answers"),
        AiModeOption(ResearchMode.CRITIQUE, Icons.Rounded.FactCheck, stringResource(R.string.ui_critique_fact_check), "Check claims, sources and bias"),
    )

    com.velunara.browser.ui.containment.VelunaraSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VelunaraGroupIconBadge(
                        shape = RoundedCornerShape(12.dp),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        size = 48.dp,
                        iconSize = 24.dp
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(24.dp))
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.ui_velunara_ai),
                            style = VelunaraText.sheetTitle
                        )
                        Text(
                            text = stringResource(R.string.ui_ai_web_research),
                            style = VelunaraText.caption,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val closeGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
                FilledTonalIconButton(
                    shape = com.velunara.browser.ui.theme.ExpressiveButtonShape,
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(40.dp)
                        .then(if (closeGlass) Modifier.liquidGlassChrome(ExpressiveButtonShape, enabled = true, sheenIntensity = 0.5f) else Modifier),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (closeGlass) com.velunara.browser.ui.containment.velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_close), modifier = Modifier.size(20.dp))
                }
            }

            // Page context + provider status
            VelunaraStatusHeroCard(
                title = pageTitle.ifBlank { domainName }.take(90),
                subtitle = domainName,
                statusText = "${selectedProvider.displayName} • ${selectedModel.substringAfterLast("/")}",
                icon = Icons.Rounded.Language,
                statusActive = !isKeyMissing,
                actionLabel = when {
                    showApiKeyConfig -> "Hide key"
                    isKeyMissing -> "Add key"
                    else -> "API key"
                },
                onActionClick = { showApiKeyConfig = !showApiKeyConfig }
            )

            // Model selection
            VelunaraSettingsSection(title = "Model", icon = Icons.Rounded.Psychology) {
                VelunaraGroup(rowCount = 2) { index, position ->
                    when {
                        index == 0 -> VelunaraGroupListRow(
                            position = position,
                            onClick = { providerMenuExpanded = true },
                            leading = { VelunaraGroupIconBadge(Icons.Rounded.Psychology) },
                            content = {
                                Text("Provider", style = VelunaraText.rowTitle)
                                Text(
                                    selectedProvider.displayName,
                                    style = VelunaraText.rowSubtitle
                                )
                            },
                            trailing = {
                                Box {
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    com.velunara.browser.ui.containment.VelunaraPopupMenu(
                                        expanded = providerMenuExpanded,
                                        onDismissRequest = { providerMenuExpanded = false }
                                    ) {
                                        AiProvider.entries.forEach { provider ->
                                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            provider.displayName,
                                                            fontWeight = if (provider == selectedProvider) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        if (provider == AiProvider.GEMINI) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                stringResource(R.string.ui_recommended),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    selectedProvider = provider
                                                    VelunaraAiResearchEngine.setSelectedProvider(context, provider)
                                                    selectedModel = VelunaraAiResearchEngine.getSelectedModel(context, provider)
                                                    apiKey = VelunaraAiResearchEngine.getApiKey(context, provider)
                                                    showApiKeyConfig = apiKey.isBlank() && provider != AiProvider.CUSTOM
                                                    providerMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        )

                        isCustomProvider -> AiFieldRow(position) {
                            TextField(
                                value = selectedModel,
                                onValueChange = { newModel ->
                                    selectedModel = newModel
                                    VelunaraAiResearchEngine.setSelectedModel(context, selectedProvider, newModel)
                                },
                                label = { Text(stringResource(R.string.ui_model_id)) },
                                placeholder = { Text(stringResource(R.string.ui_llama3_mistral)) },
                                singleLine = true,
                                leadingIcon = { Icon(Icons.Rounded.Memory, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                shape = RoundedCornerShape(16.dp),
                                colors = aiFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        else -> VelunaraGroupListRow(
                            position = position,
                            onClick = { modelMenuExpanded = true },
                            leading = {
                                VelunaraGroupIconBadge(
                                    Icons.Rounded.Memory,
                                    container = MaterialTheme.colorScheme.secondaryContainer,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            },
                            content = {
                                Text("Model", style = VelunaraText.rowTitle)
                                Text(
                                    selectedModel.substringAfterLast("/"),
                                    style = VelunaraText.rowSubtitle
                                )
                            },
                            trailing = {
                                Box {
                                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    com.velunara.browser.ui.containment.VelunaraPopupMenu(
                                        expanded = modelMenuExpanded,
                                        onDismissRequest = { modelMenuExpanded = false }
                                    ) {
                                        selectedProvider.availableModels.forEach { model ->
                                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                                text = { Text(model) },
                                                onClick = {
                                                    selectedModel = model
                                                    VelunaraAiResearchEngine.setSelectedModel(context, selectedProvider, model)
                                                    modelMenuExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // Inline API key setup
            AnimatedVisibility(
                visible = showApiKeyConfig,
                enter = fadeIn(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultSpatialSpec()),
                exit = fadeOut(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.fastSpatialSpec())
            ) {
                val keyRows = buildList {
                    if (isCustomProvider) add(AiKeyRow.ENDPOINT)
                    add(AiKeyRow.KEY)
                    if (selectedProvider.keyUrl.isNotBlank()) add(AiKeyRow.GET_KEY)
                    add(AiKeyRow.MANAGE)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VelunaraSettingsSection(
                        title = if (isCustomProvider) "Custom AI endpoint" else "${selectedProvider.displayName} API key",
                        icon = Icons.Rounded.VpnKey
                    ) {
                        VelunaraGroup(rowCount = keyRows.size) { index, position ->
                            when (keyRows[index]) {
                                AiKeyRow.ENDPOINT -> AiFieldRow(position) {
                                    TextField(
                                        value = customEndpoint,
                                        onValueChange = { newEp ->
                                            customEndpoint = newEp
                                            VelunaraAiResearchEngine.setCustomEndpoint(context, newEp)
                                        },
                                        label = { Text(stringResource(R.string.ui_endpoint_url)) },
                                        placeholder = { Text(stringResource(R.string.ui_https_api_openai_com_v1)) },
                                        supportingText = { Text("Connect local Ollama or any OpenAI-compatible endpoint") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = aiFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                AiKeyRow.KEY -> AiFieldRow(position) {
                                    TextField(
                                        value = apiKey,
                                        onValueChange = { newKey ->
                                            apiKey = newKey
                                            VelunaraAiResearchEngine.setApiKey(context, selectedProvider, newKey)
                                        },
                                        label = { Text(if (isCustomProvider) "API Key (Optional)" else "${selectedProvider.displayName} Key") },
                                        placeholder = { Text(if (isCustomProvider) "Paste key if required..." else "Paste your API key here...") },
                                        supportingText = { Text("Required to analyze webpages and generate insights") },
                                        singleLine = true,
                                        trailingIcon = {
                                            if (apiKey.isNotBlank()) {
                                                IconButton(onClick = {
                                                    apiKey = ""
                                                    VelunaraAiResearchEngine.setApiKey(context, selectedProvider, "")
                                                }) {
                                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_clear), modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        colors = aiFieldColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                AiKeyRow.GET_KEY -> com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                                    title = stringResource(R.string.ui_get_free_key),
                                    subtitle = "Open the ${selectedProvider.displayName} key page",
                                    position = position,
                                    onClick = {
                                        try {
                                            VelunaraBrowserUtils.intentURL(context, Uri.parse(selectedProvider.keyUrl))
                                        } catch (e: Exception) { e.printStackTrace() }
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.OpenInNew, contentDescription = null) }
                                )

                                AiKeyRow.MANAGE -> com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                                    title = stringResource(R.string.ui_manage_keys),
                                    subtitle = "Providers, models and grounding in Settings",
                                    position = position,
                                    onClick = { openAiHub() },
                                    leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) }
                                )
                            }
                        }
                    }

                    if (apiKey.isNotBlank() || isCustomProvider) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(onClick = { showApiKeyConfig = false }) {
                                Text(stringResource(R.string.ui_done), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Research mode
            VelunaraSettingsSection(title = stringResource(R.string.ui_research_mode), icon = Icons.Rounded.Tune) {
                VelunaraGroup(rowCount = modeOptions.size) { index, position ->
                    val option = modeOptions[index]
                    val selected = selectedMode == option.mode
                    VelunaraGroupListRow(
                        position = position,
                        selected = selected,
                        onClick = { selectedMode = option.mode },
                        leading = {
                            VelunaraGroupIconBadge(
                                option.icon,
                                container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        },
                        content = {
                            Text(option.title, style = VelunaraText.rowTitle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                            Text(
                                option.subtitle,
                                style = VelunaraText.rowSubtitle
                            )
                        },
                        trailing = { RadioButton(selected = selected, onClick = null) }
                    )
                }
            }

            // Custom question
            Column {
                VelunaraSectionLabel("Ask your own question")
                val askGlass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
                val askShape = MaterialTheme.shapes.extraLarge
                Surface(
                    shape = askShape,
                    color = if (askGlass) com.velunara.browser.ui.containment.velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (askGlass) Modifier.liquidGlassChrome(askShape, enabled = true, sheenIntensity = 0.55f) else Modifier)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        TextField(
                            value = customPromptText,
                            onValueChange = {
                                customPromptText = it
                                if (it.isNotBlank()) selectedMode = ResearchMode.CUSTOM
                            },
                            placeholder = {
                                Text(
                                    stringResource(R.string.ui_ask_custom_question_about_this),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = {
                                runResearch(if (customPromptText.isNotBlank()) ResearchMode.CUSTOM else selectedMode, customPromptText)
                            }),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedVisibility(
                            visible = customPromptText.isNotBlank(),
                            enter = fadeIn(animationSpec = VelunaraSpring.calm()) + scaleIn(animationSpec = VelunaraSpring.calm()),
                            exit = fadeOut(animationSpec = VelunaraSpring.calm()) + scaleOut(animationSpec = VelunaraSpring.calm())
                        ) {
                            IconButton(onClick = { customPromptText = "" }) {
                                Icon(
                                    Icons.Rounded.Clear,
                                    contentDescription = stringResource(R.string.ui_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Primary action
            var modeSplitMenuExpanded by remember { mutableStateOf(false) }

            Box(modifier = Modifier.fillMaxWidth()) {
                ExpressiveSplitButton(
                    label = if (isLoading) "Analyzing..." else (if (customPromptText.isNotBlank()) "Ask ${selectedProvider.displayName}" else "Analyze Page"),
                    onPrimaryClick = {
                        if (!isLoading) {
                            runResearch(if (customPromptText.isNotBlank()) ResearchMode.CUSTOM else selectedMode, customPromptText)
                        }
                    },
                    onMenuClick = {
                        if (!isLoading) {
                            modeSplitMenuExpanded = !modeSplitMenuExpanded
                        }
                    },
                    icon = Icons.Rounded.AutoAwesome,
                    isMenuExpanded = modeSplitMenuExpanded,
                    variant = SplitButtonVariant.FILLED,
                    height = 54.dp,
                    modifier = Modifier.fillMaxWidth()
                )

                com.velunara.browser.ui.containment.VelunaraPopupMenu(
                    expanded = modeSplitMenuExpanded,
                    onDismissRequest = { modeSplitMenuExpanded = false }
                ) {
                    ResearchMode.values().forEach { mode ->
                        com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                            text = { Text(mode.title.ifBlank { "Custom Query" }) },
                            onClick = {
                                modeSplitMenuExpanded = false
                                selectedMode = mode
                                runResearch(mode, customPromptText)
                            },
                            leadingIcon = {
                                Icon(
                                    when (mode) {
                                        ResearchMode.SUMMARY -> Icons.Rounded.Summarize
                                        ResearchMode.DEEP_RESEARCH -> Icons.Rounded.Psychology
                                        ResearchMode.KEY_QA -> Icons.Rounded.FormatListBulleted
                                        ResearchMode.CRITIQUE -> Icons.Rounded.Verified
                                        ResearchMode.CUSTOM -> Icons.Rounded.Edit
                                    },
                                    contentDescription = null
                                )
                            }
                        )
                    }
                }
            }

            // Loading
            AnimatedVisibility(
                visible = isLoading,
                enter = fadeIn(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultSpatialSpec()),
                exit = fadeOut(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkVertically(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.fastSpatialSpec())
            ) {
                VelunaraHeroCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(
                            size = 48.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(R.string.ui_researching_synthesizing),
                                style = VelunaraText.cardTitle
                            )
                            Text(
                                selectedProvider.displayName,
                                style = VelunaraText.cardBody
                            )
                        }
                    }
                }
            }

            // Error
            AnimatedVisibility(
                visible = errorMessage != null,
                enter = fadeIn(animationSpec = VelunaraSpring.calm()) + expandVertically(animationSpec = VelunaraSpring.calm()),
                exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
            ) {
                errorMessage?.let { err ->
                    VelunaraHeroCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VelunaraGroupIconBadge(
                                shape = RoundedCornerShape(12.dp),
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                                size = 40.dp,
                                iconSize = 20.dp
                            ) {
                                Icon(Icons.Rounded.WarningAmber, contentDescription = null)
                            }
                            Text(
                                err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { errorMessage = null }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.ui_dismiss),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Result
            AnimatedVisibility(
                visible = responseResult != null,
                enter = fadeIn(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = androidx.compose.material3.MaterialTheme.motionScheme.defaultSpatialSpec()),
                exit = fadeOut(animationSpec = VelunaraSpring.calm()) + shrinkVertically(animationSpec = VelunaraSpring.calm())
            ) {
                responseResult?.let { response ->
                    VelunaraHeroCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VelunaraGroupIconBadge(
                                        shape = RoundedCornerShape(12.dp),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        size = 36.dp,
                                        iconSize = 18.dp
                                    ) {
                                        Icon(Icons.Rounded.SmartToy, contentDescription = null)
                                    }
                                    Text(
                                        stringResource(R.string.ui_ai_insights),
                                        style = VelunaraText.cardTitle
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalIconButton(
                                        shape = com.velunara.browser.ui.theme.ExpressiveButtonShape,
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("AI Research", response))
                                            com.velunara.browser.view.VelunaraToast.show(context, "Research copied to clipboard")
                                        },
                                        modifier = Modifier.size(38.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.ui_copy), modifier = Modifier.size(18.dp))
                                    }

                                    FilledTonalIconButton(
                                        shape = com.velunara.browser.ui.theme.ExpressiveButtonShape,
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "AI Research: $pageTitle")
                                                putExtra(Intent.EXTRA_TEXT, "$pageTitle\n$pageUrl\n\nAI Insights:\n$response")
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Research"))
                                        },
                                        modifier = Modifier.size(38.dp),
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.ui_share), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            VelunaraMarkdownText(markdown = response)
                        }
                    }
                }
            }
        }
    }
}

private data class AiModeOption(
    val mode: ResearchMode,
    val icon: ImageVector,
    val title: String,
    val subtitle: String
)

private enum class AiKeyRow { ENDPOINT, KEY, GET_KEY, MANAGE }

@Composable
private fun aiFieldColors(): TextFieldColors {
    val glass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
    // Opaque field fills sit on top of the glass card and look like a flat dark slab.
    val fill = if (glass) Color.Black.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest
    return TextFieldDefaults.colors(
        focusedContainerColor = fill,
        unfocusedContainerColor = fill,
        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
        unfocusedIndicatorColor = Color.Transparent,
    )
}

// Grouped-container host for form fields so they line up with the other containment rows.
@Composable
private fun AiFieldRow(
    position: VelunaraGroupPosition,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = com.velunara.browser.ui.containment.isLiquidGlassEnabled("sp_liquid_glass_containments")
    val rowShape = velunaraGroupShape(position)
    Card(
        shape = rowShape,
        colors = CardDefaults.cardColors(
            containerColor = if (glass) com.velunara.browser.ui.containment.velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (glass) Modifier.liquidGlassChrome(rowShape, enabled = true, sheenIntensity = 0.5f) else Modifier), glass = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            content = content
        )
    }
}
