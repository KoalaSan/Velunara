package com.velunara.browser.home.news

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.velunara.browser.R
import com.velunara.browser.ui.theme.VelunaraText
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SAVED = "news_saved_articles"
private const val HISTORY = "news_article_history"

@Composable
fun VelunaraNewsSection(
    onArticleClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onTranslateArticle: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val manager = VelunaraNewsManager
    var catalog by remember { mutableStateOf<List<NewsSource>?>(null) }
    var subscriptions by remember { mutableStateOf(emptyList<NewsSource>()) }
    var articles by remember { mutableStateOf(manager.cachedArticles(context)) }
    var saved by remember { mutableStateOf(manager.articles(context, SAVED)) }
    var history by remember { mutableStateOf(manager.articles(context, HISTORY)) }
    var enabled by remember { mutableStateOf(manager.isNewsEnabled(context)) }
    var layout by remember { mutableIntStateOf(manager.layout(context)) }
    var loading by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        catalog = withContext(Dispatchers.IO) { manager.catalog(context) }
        subscriptions = manager.subscriptions(context, catalog.orEmpty())
    }
    val shouldFetch = enabled || open
    LaunchedEffect(shouldFetch, subscriptions, refresh) {
        if (!shouldFetch || subscriptions.isEmpty()) {
            loading = false
        } else {
            loading = true
            val fresh = manager.refreshCache(context, subscriptions)
            if (fresh.isNotEmpty()) articles = fresh
            loading = false
        }
    }

    fun save(article: NewsArticle) {
        saved = if (saved.any { it.url == article.url }) saved.filterNot { it.url == article.url }
            else (listOf(article) + saved).take(250)
        manager.setArticles(context, SAVED, saved)
    }

    fun visit(article: NewsArticle, translate: Boolean = false) {
        history = (listOf(article) + history.filterNot { it.url == article.url }).take(250)
        manager.setArticles(context, HISTORY, history)
        open = false
        if (translate && onTranslateArticle != null) onTranslateArticle(article.url) else onArticleClick(article.url)
    }

    Column(modifier) {
        FilledTonalButton(onClick = { open = true }) {
            Icon(Icons.Rounded.Newspaper, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.news_reader_title), style = VelunaraText.rowTitle)
        }
        if (enabled && articles.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(articles.take(8), key = { it.url }) { article ->
                    NewsArticleCard(article, saved.any { it.url == article.url }, layout == 2,
                        onOpen = { visit(article) }, onSave = { save(article) },
                        modifier = Modifier.width(240.dp))
                }
            }
        }
    }

    if (open) VelunaraNewsSourceSheet(
        onDismissRequest = { open = false }, catalog = catalog.orEmpty(),
        subscriptions = subscriptions, onSubscriptions = {
            subscriptions = it.distinctBy(NewsSource::url)
            manager.setSubscriptions(context, subscriptions)
        },
        enabled = enabled, onEnabled = { enabled = it; manager.setNewsEnabled(context, it) },
        layout = layout, onLayout = { layout = it; manager.setLayout(context, it) },
        articles = articles, saved = saved, history = history, loading = loading,
        onClearHistory = { history = emptyList(); manager.setArticles(context, HISTORY, history) },
        onRefresh = { refresh++ }, onSave = ::save, onOpen = { visit(it) },
        onTranslate = onTranslateArticle?.let { { article: NewsArticle -> visit(article, true) } }
    )
}

@Composable
internal fun NewsArticleCard(
    article: NewsArticle,
    saved: Boolean,
    compact: Boolean,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onTranslate: (() -> Unit)? = null
) {
    val foreign = article.language.isBlank() ||
        Locale.forLanguageTag(article.language).language != androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large
    ) {
        Column(Modifier.fillMaxWidth()) {
            Surface(onClick = onOpen, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(if (compact) 10.dp else 16.dp)) {
                    Text(article.source, style = VelunaraText.listItemMeta, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.primary)
                    Text(article.title, style = VelunaraText.listItemTitle, maxLines = 3,
                        overflow = TextOverflow.Ellipsis)
                    if (!compact && article.description.isNotBlank()) {
                        Text(article.description, style = VelunaraText.rowSubtitle, maxLines = 4,
                            overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(Modifier.align(Alignment.End)) {
                if (onTranslate != null && foreign) {
                    IconButton(onClick = onTranslate) {
                        Icon(Icons.Rounded.Translate, stringResource(R.string.news_translate_article))
                    }
                }
                IconButton(onClick = onSave) {
                    Icon(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        stringResource(if (saved) R.string.news_unsave else R.string.news_save))
                }
            }
        }
    }
}
