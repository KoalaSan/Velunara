package com.velunara.browser.ui.components

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import com.velunara.browser.ui.glass.recordGlassWallpaper
import com.velunara.browser.ui.glass.liveGlassWallpaper
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.Image
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velunara.browser.ui.theme.VelunaraText
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.velunara.browser.compose.ai.AiProvider
import com.velunara.browser.compose.ai.VelunaraAiResearchEngine
import com.velunara.browser.compose.ai.VelunaraAiSearchManager
import com.velunara.browser.ui.theme.AppFont
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import androidx.compose.ui.res.stringResource
import com.velunara.browser.R
import com.velunara.browser.ui.containment.VelunaraGroup
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupListRow
import com.velunara.browser.ui.containment.VelunaraHeroCard
import com.velunara.browser.ui.containment.VelunaraSettingsSection
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor

object VelunaraAiSearchBridge {
    private var activeComposeView: ComposeView? = null

    @JvmStatic
    fun showAiSearchResult(
        activity: ComponentActivity,
        query: String
    ) {
        val mainActivity = activity as? com.velunara.browser.activity.MainActivity
        if (mainActivity != null) {
            mainActivity.runOnUiThread {
                mainActivity.viewModel.openAiSheet(query)
            }
            return
        }
        activity.runOnUiThread {
            try {
                activeComposeView?.let {
                    (it.parent as? android.view.ViewGroup)?.removeView(it)
                }
                activeComposeView = null

                val rootView = activity.findViewById<android.view.ViewGroup>(android.R.id.content) ?: return@runOnUiThread
                try {
                    com.velunara.browser.predictive.VelunaraContentSnapshot.capture(rootView)
                } catch (_: Throwable) {}

                var composeView: ComposeView? = null
                fun cleanup() {
                    com.velunara.browser.predictive.VelunaraContentSnapshot.clear()
                    composeView?.let { cv ->
                        (cv.parent as? android.view.ViewGroup)?.removeView(cv)
                        if (activeComposeView == cv) {
                            activeComposeView = null
                        }
                    }
                }

                val sp = androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity)
                val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                val paletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                val dynamicColor = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                val isAmoled = sp.getBoolean("sp_amoled", false)

                val colorStyle = try { ColorStyle.valueOf(styleName) } catch (e: Exception) { ColorStyle.TONAL_SPOT }

                composeView = ComposeView(activity).apply {
                    setViewTreeLifecycleOwner(activity)
                    setViewTreeViewModelStoreOwner(activity)
                    setViewTreeSavedStateRegistryOwner(activity)
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                    setContent {
                        val fontState = com.velunara.browser.ui.theme.rememberFontState()
                        VelunaraExpressiveTheme(
                            dynamicColor = dynamicColor,
                            useAmoled = isAmoled,
                            fontState = fontState,
                            colorStyle = colorStyle,
                            paletteId = paletteId
                        ) {
                            VelunaraAiSearchResultSheet(
                                query = query,
                                onDismiss = { cleanup() },
                                handleBackInternally = true
                            )
                        }
                    }
                }
                activeComposeView = composeView
                rootView.addView(
                    composeView,
                    android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraAiSearchResultSheet(
    query: String,
    onDismiss: () -> Unit,
    handleBackInternally: Boolean = false
) {
    if (handleBackInternally) {
        androidx.activity.compose.BackHandler(enabled = true, onBack = onDismiss)
    }
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    var searchQuery by remember { mutableStateOf(query) }
    var activeQuery by remember { mutableStateOf(query) }

    var selectedProvider by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedProvider(context)) }
    var selectedModel by remember { mutableStateOf(VelunaraAiResearchEngine.getSelectedModel(context, selectedProvider)) }
    var providerMenuExpanded by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(query.isNotBlank()) }
    var responseResult by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun executeSearch(targetQuery: String) {
        val trimmed = targetQuery.trim()
        if (trimmed.isBlank()) {
            isLoading = false
            return
        }
        activeQuery = trimmed
        isLoading = true
        errorMessage = null
        responseResult = null
        VelunaraAiSearchManager.executeAiSearch(context, trimmed) { result ->
            isLoading = false
            result.onSuccess { text ->
                responseResult = text
            }.onFailure { err ->
                errorMessage = err.localizedMessage ?: "AI Web Search request failed."
            }
        }
    }

    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            executeSearch(query)
        } else {
            isLoading = false
        }
    }

    var groundingOn by remember { mutableStateOf(VelunaraAiSearchManager.isGroundingEnabled(context)) }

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

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
    val sheetShape = BottomSheetDefaults.ExpandedShape
    val pillShape = MaterialTheme.shapes.extraLarge

    // The dialog window cannot blur what is behind it on every device, so frost a screenshot
    // of the screen instead. It is only recorded (never drawn) and aligned to screen position.
    val glassWallpaper = com.velunara.browser.ui.glass.rememberVelunaraGlassWallpaper()
    val glassSnapshot = remember { com.velunara.browser.predictive.VelunaraContentSnapshot.current }
    val liveContext = androidx.compose.ui.platform.LocalContext.current
    val liveSource = remember(liveContext) {
        var c: android.content.Context? = liveContext
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        (c as? android.app.Activity)?.let {
            it.findViewById<android.view.View>(R.id.main) ?: it.findViewById<android.view.View>(android.R.id.content)
        }
    }
    val frameTick = remember { mutableLongStateOf(0L) }
    LaunchedEffect(isGlass, liveSource) {
        if (isGlass && liveSource != null) {
            while (true) { withFrameNanos { frameTick.longValue = it } }
        }
    }
    val useLiveGlass = isGlass && liveSource != null
    val useSnapshotGlass = !useLiveGlass && isGlass && glassSnapshot != null && !glassSnapshot.isRecycled
    var sheetScreenPos by remember { mutableStateOf(androidx.compose.ui.unit.IntOffset.Zero) }
    val glassDensity = androidx.compose.ui.platform.LocalDensity.current

    CompositionLocalProvider(
        com.velunara.browser.ui.glass.LocalVelunaraGlassWallpaper provides (if (useLiveGlass || useSnapshotGlass) glassWallpaper else null)
    ) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned {
                val pos = it.positionOnScreen()
                sheetScreenPos = androidx.compose.ui.unit.IntOffset(pos.x.toInt(), pos.y.toInt())
            }
    ) {
    if (useLiveGlass && liveSource != null) {
        // Live: re-record the real app window behind the sheet every frame.
        Box(
            modifier = Modifier
                .matchParentSize()
                .liveGlassWallpaper(glassWallpaper, liveSource) { frameTick.longValue }
        )
    } else if (useSnapshotGlass && glassSnapshot != null) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .recordGlassWallpaper(glassWallpaper)
        ) {
            Image(
                bitmap = glassSnapshot.asImageBitmap(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
                modifier = Modifier
                    .requiredSize(
                        with(glassDensity) { glassSnapshot.width.toDp() },
                        with(glassDensity) { glassSnapshot.height.toDp() }
                    )
                    .offset { androidx.compose.ui.unit.IntOffset(-sheetScreenPos.x, -sheetScreenPos.y) }
            )
        }
    }
    Surface(
        shape = sheetShape,
        color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = null,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassChrome(shape = sheetShape, enabled = isGlass, sheenIntensity = 0.65f)
    ) {
        run {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp, bottom = 28.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // Drag handle
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .width(42.dp)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                )
            }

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
                            text = "${selectedProvider.displayName} • ${selectedModel.substringAfterLast("/")}",
                            style = VelunaraText.caption,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                FilledTonalIconButton(
                    shape = com.velunara.browser.ui.theme.ExpressiveButtonShape,
                    onClick = onDismiss,
                    modifier = Modifier.size(40.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.ui_close),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Search pill
            Surface(
                shape = pillShape,
                color = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassChrome(shape = pillShape, enabled = isGlass, sheenIntensity = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(Modifier.width(10.dp))

                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.ui_ask_anything_or_search_with),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                if (searchQuery.isNotBlank()) {
                                    executeSearch(searchQuery)
                                }
                            }
                        ),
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
                        visible = searchQuery.isNotBlank(),
                        enter = fadeIn(animationSpec = VelunaraSpring.calm()) + scaleIn(animationSpec = VelunaraSpring.calm()),
                        exit = fadeOut(animationSpec = VelunaraSpring.calm()) + scaleOut(animationSpec = VelunaraSpring.calm())
                    ) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.ui_clear_query),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    FilledIconButton(
                        onClick = {
                            if (searchQuery.isNotBlank()) {
                                executeSearch(searchQuery)
                            }
                        },
                        shape = ExpressiveButtonShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.ui_submit_query),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Search settings
            VelunaraSettingsSection(title = "Search settings", icon = Icons.Rounded.Tune) {
                VelunaraGroup(rowCount = 3) { index, position ->
                    when (index) {
                        0 -> VelunaraGroupListRow(
                            position = position,
                            onClick = { providerMenuExpanded = true },
                            leading = { VelunaraGroupIconBadge(Icons.Rounded.Psychology) },
                            content = {
                                Text("AI provider", style = VelunaraText.rowTitle)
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
                                                    Text(
                                                        provider.displayName,
                                                        fontWeight = if (provider == selectedProvider) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        if (provider == selectedProvider) Icons.Rounded.CheckCircle else Icons.Rounded.SmartToy,
                                                        contentDescription = null,
                                                        tint = if (provider == selectedProvider) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                onClick = {
                                                    selectedProvider = provider
                                                    VelunaraAiResearchEngine.setSelectedProvider(context, provider)
                                                    selectedModel = VelunaraAiResearchEngine.getSelectedModel(context, provider)
                                                    providerMenuExpanded = false
                                                    if (activeQuery.isNotBlank()) {
                                                        executeSearch(activeQuery)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        )

                        1 -> com.velunara.browser.ui.containment.VelunaraSettingsToggleRow(
                            title = "Web grounding",
                            subtitle = "Back answers with live web results",
                            icon = Icons.Rounded.Public,
                            checked = groundingOn,
                            onCheckedChange = {
                                groundingOn = it
                                VelunaraAiSearchManager.setGroundingEnabled(context, it)
                            },
                            position = position
                        )

                        else -> com.velunara.browser.ui.containment.VelunaraGroupNavigationRow(
                            title = stringResource(R.string.ui_ai_settings),
                            subtitle = "API keys, models and providers",
                            position = position,
                            onClick = { openAiHub() },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) }
                        )
                    }
                }
            }

            // State container: loading / error / result / suggestions
            AnimatedContent(
                targetState = Triple(isLoading, errorMessage, responseResult),
                transitionSpec = {
                    fadeIn(animationSpec = VelunaraSpring.calm()) togetherWith
                            fadeOut(animationSpec = VelunaraSpring.calm())
                },
                label = "AiContentState"
            ) { (loading, error, result) ->
                when {
                    loading -> {
                        VelunaraHeroCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                com.velunara.browser.compose.composable.VelunaraContainedLoadingIndicator(
                                    size = 48.dp
                                )

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.ui_researching_synthesizing),
                                        style = VelunaraText.cardTitle
                                    )
                                    Text(
                                        text = stringResource(R.string.ui_querying_with_web_grounding, selectedProvider.displayName),
                                        style = VelunaraText.cardBody
                                    )
                                }

                                Surface(
                                    shape = ExpressiveButtonShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = "\"$activeQuery\"",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    error != null -> {
                        VelunaraHeroCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    VelunaraGroupIconBadge(
                                        shape = RoundedCornerShape(12.dp),
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                        size = 44.dp,
                                        iconSize = 22.dp
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null)
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(R.string.ui_search_query_failed),
                                            style = VelunaraText.cardTitle,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = error,
                                            style = VelunaraText.cardBody,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { executeSearch(activeQuery) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.ui_retry))
                                    }

                                    FilledTonalButton(
                                        onClick = { openAiHub() },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.VpnKey, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.ui_configure_key))
                                    }
                                }
                            }
                        }
                    }

                    result != null -> {
                        VelunaraHeroCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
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
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                        }
                                        Text(
                                            text = stringResource(R.string.ui_synthesized_answer),
                                            style = VelunaraText.cardTitle
                                        )
                                    }

                                    Surface(
                                        shape = ExpressiveButtonShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest
                                    ) {
                                        Text(
                                            text = selectedProvider.displayName,
                                            style = VelunaraText.badge,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(14.dp))

                                VelunaraMarkdownText(markdown = result)

                                Spacer(Modifier.height(16.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledTonalIconButton(
                                        onClick = { executeSearch(activeQuery) },
                                        modifier = Modifier.size(40.dp),
                                        shape = ExpressiveButtonShape,
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    ) {
                                        Icon(
                                            Icons.Rounded.Refresh,
                                            contentDescription = stringResource(R.string.ui_regenerate),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    FilledTonalIconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("AI Web Search Answer", result)
                                            clipboard.setPrimaryClip(clip)
                                            com.velunara.browser.view.VelunaraToast.show(context, "Answer copied to clipboard")
                                        },
                                        modifier = Modifier.size(40.dp),
                                        shape = ExpressiveButtonShape,
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.ui_copy_answer),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    FilledTonalIconButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, "Query: $activeQuery\n\nAI Web Search Result:\n$result")
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share AI Search Answer"))
                                        },
                                        modifier = Modifier.size(40.dp),
                                        shape = ExpressiveButtonShape,
                                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    ) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = stringResource(R.string.ui_share_answer),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        data class SamplePrompt(
                            val prompt: String,
                            val executeQuery: String,
                            val isDev: Boolean = false
                        )

                        val samplePrompts = listOf(
                            SamplePrompt("What are the latest tech news headlines today?", "What are the latest tech news headlines today?"),
                            SamplePrompt("Explain quantum computing in simple terms", "Explain quantum computing in simple terms"),
                            SamplePrompt("Summarize current global weather trends", "Summarize current global weather trends"),
                            SamplePrompt(
                                "What is Nextup Resources?",
                                "What is Nextup Resources? Summarize the platform and resources at https://nextup-resource.vercel.app",
                                isDev = true
                            )
                        )

                        VelunaraSettingsSection(
                            title = stringResource(R.string.ui_suggested_questions),
                            icon = Icons.Rounded.Lightbulb
                        ) {
                            VelunaraGroup(rowCount = samplePrompts.size) { index, position ->
                                val item = samplePrompts[index]
                                VelunaraGroupListRow(
                                    position = position,
                                    onClick = {
                                        searchQuery = item.prompt
                                        executeSearch(item.executeQuery)
                                    },
                                    leading = {
                                        VelunaraGroupIconBadge(
                                            shape = RoundedCornerShape(12.dp),
                                            containerColor = if (item.isDev) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = if (item.isDev) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                            size = 44.dp,
                                            iconSize = 22.dp
                                        ) {
                                            Icon(if (item.isDev) Icons.Rounded.Code else Icons.Rounded.AutoAwesome, contentDescription = null)
                                        }
                                    },
                                    content = {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (item.isDev) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                    modifier = Modifier.padding(bottom = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "DEV",
                                                        style = VelunaraText.badge,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = item.prompt,
                                                style = VelunaraText.rowTitle
                                            )
                                        }
                                    },
                                    trailing = {
                                        Icon(
                                            Icons.Rounded.ArrowOutward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
    }
}
}
