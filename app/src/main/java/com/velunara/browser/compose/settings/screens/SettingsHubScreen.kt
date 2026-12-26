package com.velunara.browser.compose.settings.screens

import com.velunara.browser.compose.settings.hubIconAccent
import com.velunara.browser.ui.components.VelunaraSpring
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.velunara.browser.ui.components.scrollMotionBlur

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import com.velunara.browser.ui.kit.TextField
import com.velunara.browser.ui.kit.IconButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velunara.browser.compose.settings.VelunaraSettingsSearchIndex
import com.velunara.browser.compose.settings.SettingsCategory
import com.velunara.browser.ui.components.ExpressiveHeader
import com.velunara.browser.ui.components.HeaderActionIcon
import com.velunara.browser.ui.containment.VelunaraBadgeVariant
import com.velunara.browser.ui.containment.VelunaraGroupIconBadge
import com.velunara.browser.ui.containment.VelunaraGroupListRow
import com.velunara.browser.ui.containment.VelunaraSectionLabel
import com.velunara.browser.ui.containment.velunaraGroupPositionFor
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.velunara.browser.R
import com.velunara.browser.ui.theme.VelunaraText

/**
 * Main Settings Hub Screen matching RvSystem-Monitor's SettingsScreen.kt visual structure:
 * - ExpressiveHeader with title, subtitle, and back button
 * - Settings search input with clear button
 * - Typo tolerance / "Did you mean?" suggestion chip banner
 * - Search results across all settings category contents & preferences
 * - LazyColumn of grouped rows using Velunara containment surfaces
 * - 48dp icon inside primary-tinted rounded box, title, subtitle, trailing chevron
 */
@Composable
fun SettingsHubScreen(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onCategoryClick: (SettingsCategory, String?) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    isSearchOpen: Boolean = false,
    onSearchOpenChange: ((Boolean) -> Unit)? = null
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val searchResult = remember(searchQuery, context) {
        VelunaraSettingsSearchIndex.search(searchQuery, context)
    }

    val isSearching = searchQuery.isNotBlank()
    val filteredCategories = searchResult.matchingCategories
    val matchingItems = searchResult.matchingItems
    val didYouMean = searchResult.didYouMean

    var internalSearchOpen by rememberSaveable { mutableStateOf(searchQuery.isNotBlank()) }
    val effectiveSearchOpen = if (onSearchOpenChange != null) isSearchOpen else internalSearchOpen
    val toggleSearch: (Boolean) -> Unit = { open ->
        if (onSearchOpenChange != null) {
            onSearchOpenChange(open)
        } else {
            internalSearchOpen = open
        }
    }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(effectiveSearchOpen) {
        if (effectiveSearchOpen && searchQuery.isEmpty()) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val headerGlassPaneX = com.velunara.browser.ui.components.rememberHeaderGlassActive()
        val headerExtrasX: @Composable () -> Unit = {
            AnimatedVisibility(
                visible = effectiveSearchOpen,
                enter = expandVertically(animationSpec = VelunaraSpring.calm()) + fadeIn(animationSpec = VelunaraSpring.calm()),
                exit = shrinkVertically(animationSpec = VelunaraSpring.calm()) + fadeOut(animationSpec = VelunaraSpring.calm())
            ) {
                val isGlass = isLiquidGlassEnabled("sp_liquid_glass_address_bar") || isLiquidGlassEnabled("sp_liquid_glass_containments")
                val searchShape = MaterialTheme.shapes.medium
                TextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .liquidGlassChrome(shape = searchShape, enabled = isGlass, sheenIntensity = 0.45f)
                        .focusRequester(focusRequester),
                    placeholder = { Text(stringResource(R.string.ui_search_settings)) },
                    leadingIcon = { Icon(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.v_search), contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ui_clear))
                            }
                        }
                    },
                    singleLine = true,
                    shape = searchShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = if (isGlass) velunaraGroupSurfaceColor() else MaterialTheme.colorScheme.surfaceContainerHighest,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ), glass = false
                )
            }

            // Typo / Misspelling Suggestion Banner
            if (isSearching && didYouMean != null) {
                val bannerShape = RoundedCornerShape(16.dp)
                val isGlass = isLiquidGlassEnabled("sp_liquid_glass_containments")
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .then(if (isGlass) Modifier.liquidGlassChrome(bannerShape, enabled = true, sheenIntensity = 0.40f) else Modifier),
                    shape = bannerShape,
                    color = if (isGlass) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.50f) else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSearchQueryChange(didYouMean) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ui_did_you_mean),
                                style = VelunaraText.caption,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = didYouMean,
                                style = VelunaraText.rowTitle,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = stringResource(R.string.ui_apply),
                            style = VelunaraText.button,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        com.velunara.browser.ui.components.VelunaraGlassHeaderLayout(
            modifier = Modifier.fillMaxSize(),
            pageBackground = { com.velunara.browser.ui.components.VelunaraPageBackground(pageKey = "settings_hub", modifier = Modifier.fillMaxSize()) },
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,

                title = stringResource(R.string.ui_settings),
                subtitle = stringResource(R.string.design_settings_subtitle),
                onBack = onNavigateBack,
                actions = {
                    HeaderActionIcon(
                        icon = if (effectiveSearchOpen) Icons.Rounded.Close else androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.v_search),
                        contentDescription = stringResource(if (effectiveSearchOpen) R.string.ui_close_search else R.string.ui_search_settings),
                        onClick = {
                            if (effectiveSearchOpen) {
                                toggleSearch(false)
                                onSearchQueryChange("")
                            } else {
                                toggleSearch(true)
                            }
                        }
                    )
                },
                    bottomContent = if (headerGlassPaneX) { { headerExtrasX() } } else null
                )
            }
        ) { topInset ->
            Column(Modifier.fillMaxSize()) {
                if (!headerGlassPaneX) headerExtrasX()

            val hubListState = androidx.compose.foundation.lazy.rememberLazyListState()
            LazyColumn(
                state = hubListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .scrollMotionBlur(hubListState),
                contentPadding = PaddingValues(
                    top = 12.dp + topInset,
                    bottom = 24.dp,
                    start = com.velunara.browser.ui.theme.VelunaraDesignTokens.contentPadding.dp,
                    end = com.velunara.browser.ui.theme.VelunaraDesignTokens.contentPadding.dp
                ),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Matching Detailed Settings Items (when searching)
                if (isSearching && matchingItems.isNotEmpty()) {
                    item {
                        VelunaraSectionLabel(stringResource(R.string.settings_hub_matching_settings, matchingItems.size), Modifier.padding(top = 4.dp))
                    }

                    itemsIndexed(matchingItems, key = { _, item -> "${item.category.name}_${item.id}" }) { index, item ->
                        VelunaraGroupListRow(
                            position = velunaraGroupPositionFor(index, matchingItems.size),
                            onClick = { onCategoryClick(item.category, item.id) },
                            leading = { VelunaraGroupIconBadge(androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.v_search)) },
                            content = {
                                Text(
                                    item.title,
                                    style = VelunaraText.rowTitle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
                                    Text(stringResource(item.category.titleRes), style = VelunaraText.badge,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(
                                    item.subtitle,
                                    style = VelunaraText.rowSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Categories Header
                if (filteredCategories.isNotEmpty()) {
                    item {
                        VelunaraSectionLabel(
                            if (isSearching) stringResource(R.string.settings_hub_matching_categories, filteredCategories.size)
                            else stringResource(R.string.settings_hub_categories)
                        )
                    }

                    itemsIndexed(filteredCategories, key = { _, category -> category.name }) { index, category ->
                        val iconAccent = category.hubIconAccent()
                        val tileBounds = androidx.compose.runtime.remember { arrayOfNulls<androidx.compose.ui.geometry.Rect>(1) }
                        VelunaraGroupListRow(
                            position = velunaraGroupPositionFor(index, filteredCategories.size),
                            modifier = Modifier.onGloballyPositioned { tileBounds[0] = it.boundsInWindow() },
                            onClick = {
                                com.velunara.browser.ui.components.VelunaraContainerSource.set(tileBounds[0])
                                onCategoryClick(category, null)
                            },
                            leading = {
                                com.velunara.browser.ui.theme.VelunaraIconBadge(
                                    painter = painterResource(category.iconRes),
                                    accent = iconAccent,
                                    shapeKey = category.name
                                )
                            },
                            content = {
                                Text(
                                    stringResource(category.titleRes),
                                    style = VelunaraText.rowTitle,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                                Text(
                                    stringResource(category.subtitleRes),
                                    style = VelunaraText.rowSubtitle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                        )
                    }
                } else if (isSearching && matchingItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = androidx.compose.ui.graphics.vector.ImageVector.vectorResource(R.drawable.v_search),
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                                Text(
                                    text = stringResource(R.string.ui_no_settings_found_for, searchQuery),
                                    style = VelunaraText.emptyState,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
