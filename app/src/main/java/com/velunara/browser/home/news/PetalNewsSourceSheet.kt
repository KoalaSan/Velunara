package com.velunara.browser.home.news

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velunara.browser.R
import com.velunara.browser.ui.containment.VelunaraAlertDialog
import com.velunara.browser.ui.containment.VelunaraPopupMenuItem
import com.velunara.browser.ui.containment.VelunaraDialog
import com.velunara.browser.ui.containment.VelunaraSheet
import com.velunara.browser.ui.theme.VelunaraText
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class NewsView(val label: Int) {
    LATEST(R.string.news_latest), SOURCES(R.string.news_sources),
    SAVED(R.string.news_saved), HISTORY(R.string.news_history)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun VelunaraNewsSourceSheet(
    onDismissRequest: () -> Unit,
    catalog: List<NewsSource>,
    subscriptions: List<NewsSource>,
    onSubscriptions: (List<NewsSource>) -> Unit,
    enabled: Boolean,
    onEnabled: (Boolean) -> Unit,
    layout: Int,
    onLayout: (Int) -> Unit,
    articles: List<NewsArticle>,
    saved: List<NewsArticle>,
    history: List<NewsArticle>,
    loading: Boolean,
    onClearHistory: () -> Unit,
    onRefresh: () -> Unit,
    onSave: (NewsArticle) -> Unit,
    onOpen: (NewsArticle) -> Unit,
    onTranslate: ((NewsArticle) -> Unit)?
) {
    val context = LocalContext.current
    val uiLocale = LocalConfiguration.current.locales[0]
    val deviceLocale = android.content.res.Resources.getSystem().configuration.locales[0]
    val scope = rememberCoroutineScope()
    val manager = VelunaraNewsManager
    val currentSubscriptions by rememberUpdatedState(subscriptions)
    var view by remember { mutableStateOf(if (subscriptions.isEmpty()) NewsView.SOURCES else NewsView.LATEST) }
    var query by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var discovered by remember { mutableStateOf(emptyList<NewsSource>()) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableIntStateOf(0) }
    var country by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var articleSource by remember { mutableStateOf("") }
    var followedOnly by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var clearHistory by remember { mutableStateOf(false) }
    var favoriteSources by remember { mutableStateOf(manager.favorites(context)) }
    var refreshMinutes by remember { mutableStateOf(manager.refreshIntervalMinutes(context)) }
    val favorites = favoriteSources.mapTo(mutableSetOf(), NewsSource::url)
    val followed = subscriptions.mapTo(mutableSetOf(), NewsSource::url)
    val allSources = remember(catalog, subscriptions, discovered, favoriteSources, deviceLocale) {
        manager.recommended((catalog + subscriptions + discovered + favoriteSources).distinctBy(NewsSource::url), deviceLocale)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)?.use(manager::importOpml) }.getOrNull()
            }
            if (result.isNullOrEmpty()) {
                notice = R.string.news_import_error
            } else {
                val known = catalog.associateBy(NewsSource::url)
                onSubscriptions(currentSubscriptions + result.map { known[it.url] ?: it })
                notice = R.string.news_imported
            }
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-opml")) { uri ->
        if (uri != null) scope.launch {
            val sources = currentSubscriptions
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    checkNotNull(context.contentResolver.openOutputStream(uri)).use { manager.exportOpml(it, sources) }
                }.isSuccess
            }
            notice = if (success) R.string.news_exported else R.string.news_export_error
        }
    }

    val displayedArticles = when (view) {
        NewsView.LATEST -> articles
        NewsView.SAVED -> saved
        NewsView.HISTORY -> history
        NewsView.SOURCES -> emptyList()
    }
    val filteredArticles = displayedArticles.filter {
        (articleSource.isEmpty() || it.source == articleSource) &&
            (query.isBlank() || it.title.contains(query, true) || it.description.contains(query, true))
    }
    val selectedSources = allSources.filter {
        (country.isEmpty() || it.country == country) &&
            (language.isEmpty() || it.language == language) &&
            (category.isEmpty() || it.category == category) &&
            (!followedOnly || it.url in followed) && (!favoritesOnly || it.url in favorites) &&
            (query.isBlank() || it.name.contains(query, true) || it.url.contains(query, true))
    }

    fun toggle(source: NewsSource) {
        onSubscriptions(if (source.url in followed) subscriptions.filterNot { it.url == source.url }
            else subscriptions + source)
    }
    fun toggleFavorite(source: NewsSource) {
        favoriteSources = if (source.url in favorites) favoriteSources.filterNot { it.url == source.url }
            else favoriteSources + source
        manager.setFavorites(context, favoriteSources)
    }

    VelunaraSheet(
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.news_reader_title),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = Modifier.fillMaxHeight(),
        fillMaxContentHeight = true
    ) {
        LazyVerticalGrid(
            columns = if (view != NewsView.SOURCES && layout == 1) GridCells.Adaptive(164.dp) else GridCells.Fixed(1),
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NewsView.entries.forEach { option ->
                            FilterChip(selected = view == option, onClick = {
                                view = option
                                query = ""
                                articleSource = ""
                                notice = 0
                            }, label = { Text(stringResource(option.label)) })
                        }
                    }
                    TextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        label = { Text(stringResource(if (view == NewsView.SOURCES) R.string.news_search_sources else R.string.news_search_articles)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (view == NewsView.SOURCES) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Switch(checked = enabled, onCheckedChange = onEnabled)
                            Text(stringResource(R.string.news_home_toggle), style = VelunaraText.rowTitle)
                        }
                        Text(stringResource(R.string.news_background_refresh), style = VelunaraText.sectionHeader)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0L, 15L, 60L, 360L).forEach { minutes ->
                                FilterChip(
                                    selected = refreshMinutes == minutes,
                                    onClick = {
                                        refreshMinutes = minutes
                                        manager.configureBackgroundRefresh(context, minutes)
                                    },
                                    label = {
                                        Text(stringResource(when (minutes) {
                                            0L -> R.string.news_refresh_off
                                            15L -> R.string.news_refresh_15
                                            60L -> R.string.news_refresh_60
                                            else -> R.string.news_refresh_360
                                        }))
                                    }
                                )
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NewsFilter(stringResource(R.string.news_country), country,
                                allSources.map { it.country }.filter(String::isNotBlank).distinct()
                                    .map { it to Locale("", it).getDisplayCountry(uiLocale) }.sortedBy { it.second }) { country = it }
                            NewsFilter(stringResource(R.string.news_language), language,
                                allSources.map { it.language }.filter(String::isNotBlank).distinct()
                                    .map { it to Locale.forLanguageTag(it).getDisplayLanguage(uiLocale) }.sortedBy { it.second }) { language = it }
                            NewsFilter(stringResource(R.string.news_category), category,
                                allSources.map { it.category }.distinct()
                                    .map { it to stringResource(newsCategory(it)) }.sortedBy { it.second }) { category = it }
                            FilterChip(followedOnly, { followedOnly = !followedOnly },
                                label = { Text(stringResource(R.string.news_following)) })
                            FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly },
                                label = { Text(stringResource(R.string.news_favorites)) })
                        }
                        TextField(value = address, onValueChange = { address = it }, singleLine = true,
                            label = { Text(stringResource(R.string.news_address)) }, modifier = Modifier.fillMaxWidth())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(enabled = !busy && address.isNotBlank(), onClick = {
                                scope.launch {
                                    busy = true
                                    notice = 0
                                    discovered = manager.discover(address.trim())
                                    busy = false
                                    if (discovered.isEmpty()) notice = R.string.news_no_feed
                                }
                            }) { Text(stringResource(R.string.news_discover)) }
                            TextButton(onClick = { import.launch(arrayOf("*/*")) }) {
                                Text(stringResource(R.string.news_import))
                            }
                            TextButton(enabled = subscriptions.isNotEmpty(), onClick = { export.launch("Velunara.opml") }) {
                                Text(stringResource(R.string.news_export))
                            }
                        }
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (notice != 0) Text(stringResource(notice), style = VelunaraText.rowSubtitle)
                        discovered.forEach { source ->
                            SourceRow(source, source.url in followed, source.url in favorites,
                                uiLocale, { toggle(source) }, { toggleFavorite(source) })
                        }
                        Text(stringResource(R.string.news_catalog), style = VelunaraText.sectionHeader)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NewsFilter(stringResource(R.string.news_layout),
                                layout.toString(), listOf(R.string.news_cards, R.string.news_grid, R.string.news_compact)
                                    .mapIndexed { index, res -> index.toString() to stringResource(res) },
                                all = false) { onLayout(it.toInt()) }
                            NewsFilter(stringResource(R.string.news_source), articleSource,
                                displayedArticles.map { it.source }.distinct().sorted().map { it to it }) { articleSource = it }
                            if (view == NewsView.LATEST) TextButton(
                                enabled = subscriptions.isNotEmpty() && !loading, onClick = onRefresh
                            ) { Text(stringResource(R.string.news_refresh)) }
                            if (view == NewsView.HISTORY && history.isNotEmpty()) {
                                TextButton(onClick = { clearHistory = true }) { Text(stringResource(R.string.news_clear_history)) }
                            }
                        }
                        if (loading && view == NewsView.LATEST) LinearProgressIndicator(Modifier.fillMaxWidth())
                        if (filteredArticles.isEmpty() && !(loading && view == NewsView.LATEST)) {
                            Text(stringResource(R.string.news_empty), style = VelunaraText.rowSubtitle)
                        }
                    }
                }
            }
            if (view == NewsView.SOURCES) {
                if (selectedSources.isEmpty()) item {
                    Text(stringResource(R.string.news_no_sources), style = VelunaraText.rowSubtitle)
                }
                items(selectedSources, key = { it.url }) { source ->
                    SourceRow(source, source.url in followed, source.url in favorites,
                        uiLocale, { toggle(source) }, { toggleFavorite(source) })
                }
            } else {
                items(filteredArticles, key = { it.url }) { article ->
                    NewsArticleCard(article, saved.any { it.url == article.url }, layout == 2,
                        onOpen = { onOpen(article) }, onSave = { onSave(article) },
                        onTranslate = onTranslate?.let { { it(article) } })
                }
            }
        }
    }
    if (clearHistory) VelunaraAlertDialog(
        onDismissRequest = { clearHistory = false },
        title = stringResource(R.string.news_clear_history),
        confirmText = stringResource(R.string.news_clear_confirm),
        onConfirm = { onClearHistory(); clearHistory = false },
        dismissText = stringResource(android.R.string.cancel),
        onDismiss = { clearHistory = false }
    )
}

@Composable
private fun NewsFilter(label: String, value: String, options: List<Pair<String, String>>,
    all: Boolean = true, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        FilterChip(selected = value.isNotEmpty(), onClick = { expanded = true }, enabled = options.isNotEmpty(),
            label = { Text(options.firstOrNull { it.first == value }?.second ?: label, maxLines = 1,
                overflow = TextOverflow.Ellipsis) })
        if (expanded) {
            VelunaraDialog(onDismissRequest = { expanded = false }) {
                Text(label, style = VelunaraText.dialogTitle)
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    if (all) item {
                        VelunaraPopupMenuItem(
                            text = { Text(stringResource(R.string.news_filter_all)) },
                            onClick = { onChange(""); expanded = false }
                        )
                    }
                    options.forEach { (key, name) ->
                        item {
                            VelunaraPopupMenuItem(
                                text = { Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                onClick = { onChange(key); expanded = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceRow(source: NewsSource, followed: Boolean, favorite: Boolean, locale: Locale,
    onFollow: () -> Unit, onFavorite: () -> Unit) {
    val info = listOf(
        source.country.takeIf(String::isNotBlank)?.let { Locale("", it).getDisplayCountry(locale) },
        source.language.takeIf(String::isNotBlank)?.let { Locale.forLanguageTag(it).getDisplayLanguage(locale) },
        stringResource(newsCategory(source.category))
    ).filterNotNull().joinToString(" · ")
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
            if (source.url == "https://rss.dw.com/rdf/rss-en-all") {
                Surface(color = androidx.compose.ui.graphics.Color.White, shape = MaterialTheme.shapes.small) {
                    Image(painterResource(R.drawable.news_logo_dw), contentDescription = null,
                        modifier = Modifier.padding(4.dp).size(width = 112.dp, height = 30.dp))
                }
            }
            Text(source.name, style = VelunaraText.listItemTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(info, style = VelunaraText.listItemMeta, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onFollow) {
                    Text(stringResource(if (followed) R.string.news_unfollow else R.string.news_follow))
                }
                IconButton(onClick = onFavorite) {
                    Icon(if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        stringResource(if (favorite) R.string.news_unfavorite else R.string.news_favorite))
                }
            }
        }
    }
}

private fun newsCategory(category: String) = when (category) {
    "general" -> R.string.news_general
    "technology" -> R.string.news_technology
    "science" -> R.string.news_science
    "sports" -> R.string.news_sports
    "culture" -> R.string.news_culture
    "business" -> R.string.news_business
    else -> R.string.news_custom
}
