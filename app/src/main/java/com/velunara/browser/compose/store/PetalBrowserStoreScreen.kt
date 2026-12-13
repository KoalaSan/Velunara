package com.velunara.browser.compose.store

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.velunara.browser.ui.theme.ExpressiveButtonShape
import com.velunara.browser.ui.components.VelunaraExpressiveScrollBar
import com.velunara.browser.ui.components.extractFastScrollGlyph

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.Card
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.FilterChip
import com.velunara.browser.ui.kit.IconButton
import com.velunara.browser.ui.kit.FilledTonalButton
import com.velunara.browser.ui.kit.Button
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.preference.PreferenceManager
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.velunara.browser.R
import com.velunara.browser.compose.extensions.VelunaraCuratedExtensionsData
import com.velunara.browser.compose.extensions.InstallPermissionDialog
import com.velunara.browser.extensions.VelunaraExtensionManager
import com.velunara.browser.haptics.VelunaraHapticEngine
import com.velunara.browser.predictive.VelunaraContentSnapshot
import com.velunara.browser.predictive.VelunaraPredictiveBackSurface
import com.velunara.browser.predictive.VelunaraScreenWrapper
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.IconSwitch
import com.velunara.browser.ui.containment.*
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import kotlinx.coroutines.launch

/**
 * VelunaraBrowserStoreScreen
 * Material 3 Expressive Browser Store & Hub:
 * - Redesigned with Velunara Containment System (VelunaraSettingsSection, VelunaraHeroCard,
 *   VelunaraGroupListRow, VelunaraConnectedButtonGroup, VelunaraGroupIconBadge).
 * - Tab 0: Add-ons (Curated Firefox WebExtensions from AMO with 1-tap install)
 * - Tab 1: Velunara Scripts (Verified Userscripts with SHA-256 integrity verification)
 * - Tab 2: Filter Lists (AdBlock & Tracker Shield blocklist subscriptions)
 */
object VelunaraBrowserStoreBridge {
    @JvmStatic
    fun createStoreView(
        activity: ComponentActivity,
        onBackPress: () -> Unit
    ): android.view.View {
        val rootView = activity.findViewById<android.view.View>(android.R.id.content) ?: activity.window.decorView
        VelunaraContentSnapshot.capture(rootView)
        return ComposeView(activity).apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeViewModelStoreOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val snapshotBitmap = remember {
                    VelunaraContentSnapshot.current?.asImageBitmap()
                }
                DisposableEffect(Unit) {
                    onDispose { VelunaraContentSnapshot.clear() }
                }
                val sp = PreferenceManager.getDefaultSharedPreferences(activity)
                val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
                val paletteId = sp.getString("sp_palette_id", com.velunara.browser.ui.theme.defaultPaletteId) ?: com.velunara.browser.ui.theme.defaultPaletteId
                val dynamicColor = sp.getBoolean("useDynamicColor", com.velunara.browser.ui.theme.isDynamicColorSupported)
                val isAmoled = sp.getBoolean("sp_amoled", false)

                val fontState = com.velunara.browser.ui.theme.rememberFontState()
                val colorStyle = remember(styleName) {
                    try { com.velunara.browser.ui.theme.ColorStyle.valueOf(styleName) } catch (e: Exception) { com.velunara.browser.ui.theme.ColorStyle.TONAL_SPOT }
                }

                VelunaraExpressiveTheme(
                    dynamicColor = dynamicColor,
                    useAmoled = isAmoled,
                    fontState = fontState,
                    colorStyle = colorStyle,
                    paletteId = paletteId
                ) {
                    VelunaraBrowserStoreScreen(
                        onDismiss = onBackPress,
                        backgroundSnapshot = snapshotBitmap
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VelunaraBrowserStoreScreen(
    onDismiss: () -> Unit,
    backgroundSnapshot: androidx.compose.ui.graphics.ImageBitmap? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val installedExtensions by VelunaraExtensionManager.extensions.collectAsStateWithLifecycle()
    val isExtensionBusy by VelunaraExtensionManager.busy.collectAsStateWithLifecycle()
    // The install prompt used to be rendered only by the Extensions screen, which stops composing
    // while the Store is open - so Gecko waited forever for an answer and installs from the Store hung.
    val pendingInstallPrompt by VelunaraExtensionManager.pendingPrompt.collectAsStateWithLifecycle()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(VelunaraStoreCatalog.AddonCategory.ALL) }

    var installedScriptIds by remember { mutableStateOf<Set<String>>(VelunaraStoreCatalog.getInstalledScriptIds(context)) }
    var subscribedFilterIds by remember { mutableStateOf<Set<String>>(VelunaraStoreCatalog.getSubscribedFilterListIds(context)) }

    LaunchedEffect(Unit) {
        VelunaraExtensionManager.attach(context)
        VelunaraExtensionManager.refresh()
    }

    val tabItems = remember {
        listOf(
            com.velunara.browser.ui.components.VelunaraButtonGroupItem(0, "Add-ons", icon = Icons.Rounded.Extension),
            com.velunara.browser.ui.components.VelunaraButtonGroupItem(1, "Scripts", icon = Icons.Rounded.Code),
            com.velunara.browser.ui.components.VelunaraButtonGroupItem(2, "Filters", icon = Icons.Rounded.Shield)
        )
    }

    val hasSubOverlay = searchQuery.isNotEmpty()
    if (hasSubOverlay) {
        androidx.activity.compose.BackHandler(enabled = true) {
            searchQuery = ""
        }
    }

    VelunaraPredictiveBackSurface(enabled = !hasSubOverlay, onBack = onDismiss) {
        VelunaraScreenWrapper(backgroundSnapshot = backgroundSnapshot) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    VelunaraSnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    val headerGlassPaneS = com.velunara.browser.ui.components.rememberHeaderGlassActive()
                    val headerExtrasS: @Composable () -> Unit = {
                        // Containment Navigation: Connected Button Group
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            com.velunara.browser.ui.components.VelunaraChoiceButtonGroup(
                                options = tabItems,
                                selected = selectedTabIndex,
                                onSelect = { index ->
                                    selectedTabIndex = index
                                }
                            )
                        }

                        // Search Bar
                        val isGlass = isLiquidGlassEnabled("sp_liquid_glass_address_bar") || isLiquidGlassEnabled("sp_liquid_glass_containments")
                        val storeSearchShape = RoundedCornerShape(18.dp)
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(R.string.ui_store_search_hint)) },
                            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, stringResource(R.string.ui_close))
                                    }
                                }
                            },
                            singleLine = true,
                            shape = storeSearchShape,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                                unfocusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .liquidGlassChrome(shape = storeSearchShape, enabled = isGlass, sheenIntensity = 0.45f), glass = false
                        )
                    }
                    com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
                        modifier = Modifier.fillMaxSize(),
                        pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "velunara_browser_store", modifier = Modifier.fillMaxSize()) },
                        header = { headerModifier, headerBackdrop ->
                            ExpressiveHeader(
                                modifier = headerModifier,
                                backdrop = headerBackdrop,

                            title = stringResource(R.string.ui_browser_store_title),
                            subtitle = stringResource(R.string.ui_browser_store_subtitle),
                            onBack = { if (hasSubOverlay) searchQuery = "" else onDismiss() },
                                bottomContent = if (headerGlassPaneS) { { headerExtrasS() } } else null
                            )
                        }
                    ) { topInset ->
                        Column(Modifier.fillMaxSize()) {
                            if (!headerGlassPaneS) headerExtrasS()

                        // Content Pages Area with weight(1f) to ensure full layout reach
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            AnimatedContent(
                                targetState = selectedTabIndex,
                                transitionSpec = {
                                    fadeIn(animationSpec = VelunaraSpring.calm()) togetherWith fadeOut(animationSpec = VelunaraSpring.calm())
                                },
                                label = "StoreTabContentTransition"
                            ) { tabIndex ->
                                when (tabIndex) {
                                    0 -> StoreExtensionsPage(
                                        searchQuery = searchQuery,
                                        selectedCategory = selectedCategory,
                                        onSelectCategory = { selectedCategory = it },
                                        installedExtensions = installedExtensions,
                                        isBusy = isExtensionBusy,
                                        onInstall = { addon ->
                                            VelunaraExtensionManager.install(addon.downloadUrl) { success, message ->
                                                coroutineScope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        when {
                                                            success -> "Added ${addon.name} to Velunara"
                                                            message == "Installation was canceled." -> "Canceled installing ${addon.name}"
                                                            !message.isNullOrBlank() -> "${addon.name}: $message"
                                                            else -> "Failed to install ${addon.name}"
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    )
                                    1 -> StoreScriptsPage(
                                        searchQuery = searchQuery,
                                        installedScriptIds = installedScriptIds,
                                        onToggleScript = { script, install ->
                                            com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).selectionChanged(context)
                                            VelunaraStoreCatalog.setScriptInstalled(context, script.id, install)
                                            installedScriptIds = VelunaraStoreCatalog.getInstalledScriptIds(context)
                                            coroutineScope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (install) "Enabled \"${script.name}\"" else "Disabled \"${script.name}\""
                                                )
                                            }
                                        }
                                    )
                                    2 -> StoreFilterListsPage(
                                        searchQuery = searchQuery,
                                        subscribedFilterIds = subscribedFilterIds,
                                        onToggleFilterList = { filter, subscribe ->
                                            com.velunara.browser.haptics.VelunaraHapticEngine.getInstance(context).selectionChanged(context)
                                            coroutineScope.launch {
                                                val result = VelunaraStoreCatalog.setFilterListSubscribed(context, filter.id, subscribe)
                                                subscribedFilterIds = VelunaraStoreCatalog.getSubscribedFilterListIds(context)
                                                snackbarHostState.showSnackbar(
                                                    when {
                                                        !subscribe -> "Unsubscribed from ${filter.name}"
                                                        result.isSuccess -> "Subscribed to ${filter.name} (${result.getOrDefault(0)} rules)"
                                                        else -> "Subscribed, but ${result.exceptionOrNull()?.message ?: "the list couldn't be downloaded"}"
                                                    }
                                                )
                                            }
                                        }
                                    )
                                    else -> {}
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    pendingInstallPrompt?.let { prompt ->
        InstallPermissionDialog(prompt = prompt)
    }
}


// Subpage 1: Extensions / Add-ons

@Composable
private fun StoreExtensionsPage(
    searchQuery: String,
    selectedCategory: VelunaraStoreCatalog.AddonCategory,
    onSelectCategory: (VelunaraStoreCatalog.AddonCategory) -> Unit,
    installedExtensions: List<VelunaraExtensionManager.InstalledExtension>,
    isBusy: Boolean,
    onInstall: (VelunaraStoreCatalog.StoreAddon) -> Unit
) {
    val isSearching = searchQuery.isNotBlank()
    val allAddons = remember { VelunaraStoreCatalog.storeAddons }

    // When searching or specific category picked, use flattened list
    val isCategorizedView = !isSearching && selectedCategory == VelunaraStoreCatalog.AddonCategory.ALL

    // Group addons by category for structured sections
    val categorySections = remember(allAddons) {
        listOf(
            Triple(VelunaraStoreCatalog.AddonCategory.BLOCKERS, "Ad Blockers & Filters", Icons.Rounded.Shield),
            Triple(VelunaraStoreCatalog.AddonCategory.PRIVACY, "Privacy & Security", Icons.Rounded.Security),
            Triple(VelunaraStoreCatalog.AddonCategory.MEDIA, "Media & Streaming", Icons.Rounded.PlayCircle),
            Triple(VelunaraStoreCatalog.AddonCategory.TOOLS, "Utilities & Productivity", Icons.Rounded.Construction)
        )
    }

    val filteredAddons = remember(searchQuery, selectedCategory) {
        allAddons.filter { addon ->
            val matchCategory = (selectedCategory == VelunaraStoreCatalog.AddonCategory.ALL || addon.category == selectedCategory)
            val matchQuery = searchQuery.isBlank() ||
                addon.name.contains(searchQuery, ignoreCase = true) ||
                addon.description.contains(searchQuery, ignoreCase = true)
            matchCategory && matchQuery
        }
    }

    val featuredAddons = remember(allAddons) { allAddons.sortedByDescending { it.rating }.take(8) }

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(Modifier.height(com.velunara.browser.ui.components.LocalGlassHeaderInset.current))
        // Category Filter Chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(VelunaraStoreCatalog.AddonCategory.values(), key = { it.name }) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onSelectCategory(category) },
                    label = { Text(category.displayName, fontWeight = if (selectedCategory == category) FontWeight.Bold else FontWeight.Medium) },
                    border = null
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        val extensionsListState = rememberLazyListState()
        Box(modifier = Modifier.fillMaxSize().weight(1f)) {
            LazyColumn(
                state = extensionsListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = 32.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Intro Card when browsing all categories without search
            if (isCategorizedView) {
                item {
                    VelunaraHeroCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            VelunaraGroupIconBadge(
                                icon = Icons.Rounded.Extension,
                                variant = VelunaraBadgeVariant.PRIMARY,
                                size = 48.dp,
                                iconSize = 26.dp,
                                shape = RoundedCornerShape(14.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Firefox WebExtensions",
                                    style = VelunaraText.cardTitle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Curated add-ons verified for Velunara GeckoView with 1-tap installation.",
                                    style = VelunaraText.cardBody,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item(key = "featured_addons") {
                    FeaturedAddonsRow(
                        addons = featuredAddons,
                        installedExtensions = installedExtensions,
                        isBusy = isBusy,
                        onInstall = onInstall
                    )
                }

                // Render each categorized VelunaraSettingsSection
                categorySections.forEach { (category, title, icon) ->
                    val addonsInCategory = allAddons.filter { it.category == category }
                    if (addonsInCategory.isNotEmpty()) {
                        item {
                            VelunaraSettingsSection(
                                title = title,
                                icon = icon
                            ) {
                                addonsInCategory.forEachIndexed { index, addon ->
                                    val isInstalled = installedExtensions.any { VelunaraStoreCatalog.isAddonInstalled(addon, it) }
                                    val position = velunaraGroupPositionFor(index, addonsInCategory.size)
                                    StoreAddonRow(
                                        addon = addon,
                                        position = position,
                                        isInstalled = isInstalled,
                                        isBusy = isBusy,
                                        onInstall = onInstall
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Flattened search or filtered category view
                item {
                    VelunaraSettingsSection(
                        title = if (isSearching) "Search Results (${filteredAddons.size})" else selectedCategory.displayName,
                        icon = if (isSearching) Icons.Rounded.Search else Icons.Rounded.Extension
                    ) {
                        if (filteredAddons.isEmpty()) {
                            StoreEmptyStateCard(
                                message = "No matching add-ons found",
                                icon = Icons.Rounded.ExtensionOff
                            )
                        } else {
                            filteredAddons.forEachIndexed { index, addon ->
                                val isInstalled = installedExtensions.any { VelunaraStoreCatalog.isAddonInstalled(addon, it) }
                                val position = velunaraGroupPositionFor(index, filteredAddons.size)
                                StoreAddonRow(
                                    addon = addon,
                                    position = position,
                                    isInstalled = isInstalled,
                                    isBusy = isBusy,
                                    onInstall = onInstall
                                )
                            }
                        }
                    }
                }
            }
        }

        VelunaraExpressiveScrollBar(
            listState = extensionsListState,
            modifier = Modifier.align(Alignment.CenterEnd),
            dragLabelProvider = { index ->
                filteredAddons.getOrNull(index)?.name?.let {
                    com.velunara.browser.ui.components.extractFastScrollGlyph(it)
                }
            }
        )
        }
    }
}

// Top-rated add-ons in a horizontal uncontained carousel (fixed width cards, no mask).
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FeaturedAddonsRow(
    addons: List<VelunaraStoreCatalog.StoreAddon>,
    installedExtensions: List<VelunaraExtensionManager.InstalledExtension>,
    isBusy: Boolean,
    onInstall: (VelunaraStoreCatalog.StoreAddon) -> Unit
) {
    if (addons.isEmpty()) return
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.ui_store_featured),
            style = VelunaraText.sectionHeader,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        val state = androidx.compose.material3.carousel.rememberCarouselState { addons.size }
        androidx.compose.material3.carousel.HorizontalUncontainedCarousel(
            state = state,
            itemWidth = 156.dp,
            itemSpacing = 8.dp,
            modifier = Modifier.fillMaxWidth().height(148.dp),
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) { index ->
            val addon = addons[index]
            val isInstalled = installedExtensions.any { VelunaraStoreCatalog.isAddonInstalled(addon, it) }
            val iconUrl = VelunaraCuratedExtensionsData.getAmoIconUrl(addon.amoSlug) ?: VelunaraCuratedExtensionsData.getAmoIconUrl(addon.id)
            val visual = VelunaraCuratedExtensionsData.getVisual(addon.amoSlug)
            Surface(
                onClick = { if (!isInstalled && !isBusy) onInstall(addon) },
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!iconUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(iconUrl).crossfade(true).build(),
                                contentDescription = addon.name,
                                modifier = Modifier.size(32.dp)
                            )
                        } else {
                            Icon(visual?.icon ?: Icons.Rounded.Extension, null, tint = visual?.accentColor ?: MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                        }
                    }
                    Column {
                        Text(addon.name, style = VelunaraText.cardTitle, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            text = if (isInstalled) stringResource(R.string.ui_store_installed_short) else addon.category.displayName,
                            style = VelunaraText.cardBody,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreAddonRow(
    addon: VelunaraStoreCatalog.StoreAddon,
    position: VelunaraGroupPosition,
    isInstalled: Boolean,
    isBusy: Boolean,
    onInstall: (VelunaraStoreCatalog.StoreAddon) -> Unit
) {
    val iconUrl = VelunaraCuratedExtensionsData.getAmoIconUrl(addon.amoSlug) ?: VelunaraCuratedExtensionsData.getAmoIconUrl(addon.id)
    val visual = VelunaraCuratedExtensionsData.getVisual(addon.amoSlug)

    VelunaraGroupListRow(
        position = position,
        onClick = { if (!isInstalled && !isBusy) onInstall(addon) },
        leading = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (!iconUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(iconUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = addon.name,
                        modifier = Modifier.size(32.dp)
                    )
                } else {
                    Icon(
                        imageVector = visual?.icon ?: Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = visual?.accentColor ?: MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        content = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = addon.name,
                    style = VelunaraText.rowTitle,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(11.dp))
                        Text(addon.rating.toString(), style = VelunaraText.badge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
            Text(
                text = addon.description,
                style = VelunaraText.cardBody,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailing = {
            if (isInstalled) {
                FilledTonalButton(
                    onClick = {},
                    enabled = false,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.ui_store_installed), fontWeight = FontWeight.SemiBold)
                }
            } else {
                Button(
                    onClick = { onInstall(addon) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(stringResource(R.string.ui_store_install), fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}


// Subpage 2: Velunara Scripts ("Toppings")

@Composable
private fun StoreScriptsPage(
    searchQuery: String,
    installedScriptIds: Set<String>,
    onToggleScript: (VelunaraStoreCatalog.StoreScript, Boolean) -> Unit
) {
    val filteredScripts = remember(searchQuery) {
        VelunaraStoreCatalog.storeScripts.filter { script ->
            searchQuery.isBlank() ||
                script.name.contains(searchQuery, ignoreCase = true) ||
                script.description.contains(searchQuery, ignoreCase = true)
        }
    }

    val scriptsListState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = scriptsListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp + com.velunara.browser.ui.components.LocalGlassHeaderInset.current,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            VelunaraHeroCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VelunaraGroupIconBadge(
                        icon = Icons.Rounded.Verified,
                        variant = VelunaraBadgeVariant.SECONDARY,
                        size = 48.dp,
                        iconSize = 26.dp,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ui_store_verified_by_velunara),
                            style = VelunaraText.cardTitle,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.ui_store_scripts_catalog_desc),
                            style = VelunaraText.cardBody,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            VelunaraSettingsSection(
                title = "Verified Userscripts (${filteredScripts.size})",
                icon = Icons.Rounded.Code
            ) {
                if (filteredScripts.isEmpty()) {
                    StoreEmptyStateCard(
                        message = "No matching scripts found",
                        icon = Icons.Rounded.CodeOff
                    )
                } else {
                    filteredScripts.forEachIndexed { index, script ->
                        val isInstalled = installedScriptIds.contains(script.id)
                        val isVerified = remember(script.id) { script.verifyIntegrity() }
                        val position = velunaraGroupPositionFor(index, filteredScripts.size)

                        VelunaraGroupListRow(
                            position = position,
                            onClick = { onToggleScript(script, !isInstalled) },
                            leading = {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isInstalled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Javascript,
                                        contentDescription = null,
                                        tint = if (isInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            },
                            content = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = script.name,
                                        style = VelunaraText.rowTitle,
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    if (isVerified) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = "SHA-256",
                                                style = VelunaraText.badge,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = script.description,
                                    style = VelunaraText.rowSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailing = {
                                IconSwitch(
                                    checked = isInstalled,
                                    icon = Icons.Rounded.Code,
                                    onCheckedChange = { onToggleScript(script, it) }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

        VelunaraExpressiveScrollBar(
            listState = scriptsListState,
            modifier = Modifier.align(Alignment.CenterEnd),
            dragLabelProvider = { index ->
                filteredScripts.getOrNull(index)?.name?.let {
                    com.velunara.browser.ui.components.extractFastScrollGlyph(it)
                }
            }
        )
    }
}


// Subpage 3: Filter Lists

@Composable
private fun StoreFilterListsPage(
    searchQuery: String,
    subscribedFilterIds: Set<String>,
    onToggleFilterList: (VelunaraStoreCatalog.StoreFilterList, Boolean) -> Unit
) {
    val filteredLists = remember(searchQuery) {
        VelunaraStoreCatalog.storeFilterLists.filter { list ->
            searchQuery.isBlank() ||
                list.name.contains(searchQuery, ignoreCase = true) ||
                list.description.contains(searchQuery, ignoreCase = true)
        }
    }

    val filterListsState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = filterListsState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp + com.velunara.browser.ui.components.LocalGlassHeaderInset.current,
            bottom = 32.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            VelunaraHeroCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    VelunaraGroupIconBadge(
                        icon = Icons.Rounded.Shield,
                        variant = VelunaraBadgeVariant.SURFACE_TONAL,
                        size = 48.dp,
                        iconSize = 26.dp,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Velunara Shield Filters",
                            style = VelunaraText.cardTitle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.ui_store_filter_catalog_desc),
                            style = VelunaraText.cardBody,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            VelunaraSettingsSection(
                title = "Blocklist Subscriptions (${filteredLists.size})",
                icon = Icons.Rounded.FilterList
            ) {
                if (filteredLists.isEmpty()) {
                    StoreEmptyStateCard(
                        message = "No matching filter lists found",
                        icon = Icons.Rounded.FilterListOff
                    )
                } else {
                    filteredLists.forEachIndexed { index, filter ->
                        val isSubscribed = subscribedFilterIds.contains(filter.id)
                        val position = velunaraGroupPositionFor(index, filteredLists.size)

                        VelunaraGroupListRow(
                            position = position,
                            onClick = { onToggleFilterList(filter, !isSubscribed) },
                            leading = {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (isSubscribed) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.FilterList,
                                        contentDescription = null,
                                        tint = if (isSubscribed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            },
                            content = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = filter.name,
                                        style = VelunaraText.rowTitle,
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = 2,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                                    ) {
                                        Text(
                                            text = filter.ruleCount,
                                            style = VelunaraText.badge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = filter.description,
                                    style = VelunaraText.rowSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailing = {
                                IconSwitch(
                                    checked = isSubscribed,
                                    icon = Icons.Rounded.Shield,
                                    onCheckedChange = { onToggleFilterList(filter, it) }
                                )
                            }
                        )
                    }
                }
            }
        }
    }

        VelunaraExpressiveScrollBar(
            listState = filterListsState,
            modifier = Modifier.align(Alignment.CenterEnd),
            dragLabelProvider = { index ->
                filteredLists.getOrNull(index)?.name?.let {
                    com.velunara.browser.ui.components.extractFastScrollGlyph(it)
                }
            }
        )
    }
}

// Clean Material 3 Expressive empty state card for store pages
@Composable
private fun StoreEmptyStateCard(
    message: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        shape = velunaraGroupShape(VelunaraGroupPosition.SINGLE),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(ExpressiveButtonShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = message,
                style = VelunaraText.emptyState,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
