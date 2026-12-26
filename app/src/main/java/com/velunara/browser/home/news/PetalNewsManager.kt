package com.velunara.browser.home.news

import android.content.Context
import android.text.Html
import android.util.Xml
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.io.InputStream
import java.io.OutputStream
import java.io.StringReader
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

data class NewsSource(
    val name: String,
    val url: String,
    val country: String = "",
    val language: String = "",
    val category: String = "custom"
)

data class NewsArticle(
    val title: String,
    val url: String,
    val source: String,
    val description: String = "",
    val language: String = ""
)

object VelunaraNewsManager {
    const val PREF_BRAVE_NEWS_ENABLED = "velunara_builtin_brave_news"
    private const val SELECTED = "velunara_news_subscriptions"
    private const val FAVORITES = "velunara_news_favorites"
    private const val CACHE = "velunara_news_article_cache"
    private const val CACHE_TIME = "velunara_news_article_cache_time"
    private const val REFRESH_MINUTES = "velunara_news_refresh_minutes"
    private const val WORK_NAME = "velunara_news_refresh"
    private const val CATALOG_JSON = "velunara_news_catalog_json"
    private const val CATALOG_ETAG = "velunara_news_catalog_etag"
    private const val CATALOG_MODIFIED = "velunara_news_catalog_last_modified"
    private const val LIMIT = 4L * 1024 * 1024
    private val concurrentRequests = Semaphore(6)
    private val legacy = mapOf(
        "bbc" to "https://feeds.bbci.co.uk/news/world/rss.xml",
        "verge" to "https://www.theverge.com/rss/index.xml",
        "arstechnica" to "https://feeds.arstechnica.com/arstechnica/index",
        "wired" to "https://www.wired.com/feed/rss",
        "androidauthority" to "https://www.androidauthority.com/feed/",
        "hackernews" to "https://news.ycombinator.com/rss",
        "techcrunch" to "https://techcrunch.com/feed/"
    )
    private val client = OkHttpClient.Builder()
        .callTimeout(15, TimeUnit.SECONDS)
        .followSslRedirects(false)
        .build()

    private fun prefs(context: Context) =
        PreferenceManager.getDefaultSharedPreferences(context.applicationContext)

    fun isNewsEnabled(context: Context) = prefs(context).getBoolean(PREF_BRAVE_NEWS_ENABLED, false)
    fun setNewsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(PREF_BRAVE_NEWS_ENABLED, enabled).apply()
    }

    private fun readArray(raw: String?): List<JSONObject> = runCatching {
        val array = JSONArray(raw ?: "[]")
        List(array.length()) { array.getJSONObject(it) }
    }.getOrDefault(emptyList())

    private fun readSources(raw: String?) = readArray(raw).map {
        NewsSource(it.optString("name"), it.optString("url"), it.optString("country"),
            it.optString("language"), it.optString("category", "custom"))
    }.filter { secureUrl(it.url) != null }

    fun catalog(context: Context): List<NewsSource> {
        val local = prefs(context).getString(CATALOG_JSON, null)?.let(::readSources).orEmpty()
        if (local.isNotEmpty()) return local
        return readSources(context.assets.open("news/catalog.json").bufferedReader().use { it.readText() })
    }

    /** Fetches an optional signed catalog envelope without replacing the bundled fallback on error.
     * The endpoint must return {version, sha256, sources:[...]}; validators use ETag/Last-Modified.
     */
    suspend fun refreshCatalog(context: Context, endpoint: String): Boolean = withContext(Dispatchers.IO) {
        val target = secureUrl(endpoint) ?: return@withContext false
        val preferences = prefs(context)
        val builder = Request.Builder().url(target).header("User-Agent", "Velunara RSS/1.0")
        preferences.getString(CATALOG_ETAG, null)?.let { builder.header("If-None-Match", it) }
        preferences.getString(CATALOG_MODIFIED, null)?.let { builder.header("If-Modified-Since", it) }
        safely {
            client.newCall(builder.build()).execute().use { response ->
                if (response.code == 304) return@use true
                if (!response.isSuccessful) return@use false
                val body = response.body?.string()?.takeIf { it.length <= LIMIT.toInt() } ?: return@use false
                val envelope = JSONObject(body)
                val sources = envelope.optJSONArray("sources") ?: return@use false
                val canonical = sources.toString()
                val expected = envelope.optString("sha256").lowercase(Locale.ROOT)
                val actual = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray()).joinToString("") { "%02x".format(it) }
                if (expected.isBlank() || expected != actual) return@use false
                val valid = readSources(canonical)
                if (valid.isEmpty() || valid.size != sources.length()) return@use false
                preferences.edit().putString(CATALOG_JSON, canonical)
                    .putString("velunara_news_catalog_version", envelope.optString("version"))
                    .putString(CATALOG_ETAG, response.header("ETag"))
                    .putString(CATALOG_MODIFIED, response.header("Last-Modified")).apply()
                true
            }
        } ?: false
    }

    fun recommended(sources: List<NewsSource>, locale: Locale): List<NewsSource> =
        sources.sortedWith(compareBy<NewsSource> {
            when {
                locale.language == "es" && it.country == "ES" -> 0
                it.country.isNotEmpty() && it.country == locale.country && it.language == locale.language -> 1
                it.language == locale.language -> 2
                it.country.isNotEmpty() && it.country == locale.country -> 3
                else -> 4
            }
        }.thenBy { it.name.lowercase(locale) })

    fun subscriptions(context: Context, catalog: List<NewsSource>): List<NewsSource> {
        val settings = prefs(context)
        if (settings.contains(SELECTED)) return readSources(settings.getString(SELECTED, null))
        val oldIds = settings.getStringSet("velunara_news_selected_sources", emptySet()).orEmpty()
        return oldIds.mapNotNull { id ->
            val url = legacy[id] ?: return@mapNotNull null
            catalog.firstOrNull { it.url == url } ?: NewsSource(url.toHttpUrlOrNull()?.host ?: id, url)
        }
    }

    fun setSubscriptions(context: Context, sources: List<NewsSource>) {
        storeSources(context, SELECTED, sources)
    }

    fun favorites(context: Context): List<NewsSource> =
        readSources(prefs(context).getString(FAVORITES, null))

    fun setFavorites(context: Context, sources: List<NewsSource>) {
        storeSources(context, FAVORITES, sources)
    }

    private fun storeSources(context: Context, key: String, sources: List<NewsSource>) {
        val json = JSONArray()
        sources.distinctBy { it.url }.forEach {
            json.put(JSONObject().put("name", it.name).put("url", it.url).put("country", it.country)
                .put("language", it.language).put("category", it.category))
        }
        prefs(context).edit().putString(key, json.toString()).apply()
    }

    fun articles(context: Context, key: String) = readArray(prefs(context).getString(key, null)).map {
        NewsArticle(it.optString("title"), it.optString("url"), it.optString("source"),
            it.optString("description"), it.optString("language"))
    }.filter { secureUrl(it.url) != null }

    fun setArticles(context: Context, key: String, articles: List<NewsArticle>) {
        val array = JSONArray()
        articles.distinctBy { it.url }.take(250).forEach {
            array.put(JSONObject().put("title", it.title).put("url", it.url).put("source", it.source)
                .put("description", it.description).put("language", it.language))
        }
        prefs(context).edit().putString(key, array.toString()).apply()
    }

    fun layout(context: Context) = prefs(context).getInt("news_layout", 0).coerceIn(0, 2)
    fun setLayout(context: Context, value: Int) {
        prefs(context).edit().putInt("news_layout", value).apply()
    }

    fun cachedArticles(context: Context): List<NewsArticle> = articles(context, CACHE)

    fun cacheAgeMillis(context: Context): Long =
        (System.currentTimeMillis() - prefs(context).getLong(CACHE_TIME, 0L)).coerceAtLeast(0L)

    fun refreshIntervalMinutes(context: Context): Long =
        prefs(context).getLong(REFRESH_MINUTES, 0L).coerceIn(0L, 7L * 24L * 60L)

    fun configureBackgroundRefresh(context: Context, minutes: Long) {
        val value = minutes.coerceIn(0L, 7L * 24L * 60L)
        prefs(context).edit().putLong(REFRESH_MINUTES, value).apply()
        val work = WorkManager.getInstance(context.applicationContext)
        if (value == 0L) {
            work.cancelUniqueWork(WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<VelunaraNewsRefreshWorker>(
            value.coerceAtLeast(15L), TimeUnit.MINUTES
        ).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        work.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun secureUrl(url: String): HttpUrl? = url.trim().toHttpUrlOrNull()?.takeIf {
        it.isHttps && it.username.isEmpty() && it.password.isEmpty()
    }?.newBuilder()?.fragment(null)?.build()

    private fun resolve(base: HttpUrl, url: String): HttpUrl? =
        url.trim().takeIf(String::isNotEmpty)?.let { base.resolve(it) }?.let { secureUrl(it.toString()) }

    private suspend fun request(url: HttpUrl): Pair<HttpUrl, String> =
        concurrentRequests.withPermit {
            withContext(Dispatchers.IO) {
                val request = Request.Builder().url(url).header("User-Agent", "Velunara RSS/1.0").build()
                client.newCall(request).execute().use { response ->
                    check(response.isSuccessful)
                    val body = checkNotNull(response.body)
                    val source = body.source()
                    check(!source.request(LIMIT + 1))
                    response.request.url to source.readString(body.contentType()?.charset(Charsets.UTF_8) ?: Charsets.UTF_8)
                }
            }
        }

    private inline fun <T> safely(block: () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun fetchTopArticles(sources: List<NewsSource>, maxPerFeed: Int = 8): List<NewsArticle> =
        withContext(Dispatchers.Default) {
            sources.map { source ->
                async {
                    safely {
                        val (url, body) = request(checkNotNull(secureUrl(source.url)))
                        parseFeed(body, url, source, maxPerFeed).second
                    }.orEmpty()
                }
            }.awaitAll().let { feeds ->
                (0 until maxPerFeed).flatMap { index -> feeds.mapNotNull { it.getOrNull(index) } }
                    .distinctBy { it.url }
            }
        }

    suspend fun refreshCache(context: Context, sources: List<NewsSource>, maxPerFeed: Int = 8): List<NewsArticle> {
        val fresh = fetchTopArticles(sources, maxPerFeed)
        if (fresh.isNotEmpty()) {
            setArticles(context, CACHE, fresh)
            prefs(context).edit().putLong(CACHE_TIME, System.currentTimeMillis()).apply()
        }
        return fresh
    }

    suspend fun discover(input: String): List<NewsSource> = withContext(Dispatchers.Default) {
        val address = input.trim().let { if ("://" in it) it else "https://$it" }
        val url = secureUrl(address) ?: return@withContext emptyList()
        val (base, body) = safely { request(url) } ?: return@withContext emptyList()
        val direct = safely { parseFeed(body, base, null, 1).first }
        if (direct != null) return@withContext listOf(direct)
        val htmlHead = body.substringBefore("</head>", body).replace(Regex("(?s)<!--.*?-->"), "")
        val links = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(htmlHead).mapNotNull { tag ->
            val attrs = Regex("""([\w:-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""")
                .findAll(tag.value).associate { it.groupValues[1].lowercase(Locale.ROOT) to
                    it.groupValues.drop(2).firstOrNull(String::isNotEmpty).orEmpty() }
            val rel = attrs["rel"].orEmpty().lowercase(Locale.ROOT).split(Regex("\\s+"))
            val type = attrs["type"].orEmpty().substringBefore(';').trim().lowercase(Locale.ROOT)
            if ("alternate" in rel && type in setOf("application/rss+xml", "application/atom+xml")) {
                resolve(base, plain(attrs["href"].orEmpty()))
            } else null
        }.distinct().take(12).toList()
        coroutineScope {
            links.map { link ->
                async {
                    safely {
                        val (final, xml) = request(link)
                        parseFeed(xml, final, null, 1).first
                    }
                }
            }.awaitAll().filterNotNull().distinctBy { it.url }
        }
    }

    private fun plain(html: String): String =
        Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT).toString().trim()

    private fun parser(input: String) = XmlPullParserFactory.newInstance().newPullParser().apply {
        setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
        setInput(StringReader(input))
        nextTag()
    }

    private fun XmlPullParser.readElementText(): String {
        val start = depth
        val builder = StringBuilder()
        while (true) {
            when (next()) {
                XmlPullParser.TEXT -> if (builder.length < 8192) builder.append(text.take(8192 - builder.length))
                XmlPullParser.END_TAG -> if (depth == start) return builder.toString()
                XmlPullParser.END_DOCUMENT -> error("Incomplete XML element")
            }
        }
    }

    internal fun parseFeed(
        input: String, base: HttpUrl, source: NewsSource?, maximum: Int
    ): Pair<NewsSource, List<NewsArticle>> {
        val xml = parser(input)
        val root = xml.name.lowercase(Locale.ROOT)
        require(root in setOf("rss", "rdf", "feed"))
        val channelDepth = if (root == "feed") 1 else 2
        val entryDepth = if (root == "rss") 3 else 2
        var feedName = source?.name.orEmpty()
        var language = source?.language.orEmpty().ifBlank {
            xml.getAttributeValue("http://www.w3.org/XML/1998/namespace", "lang").orEmpty()
        }
        val articles = mutableListOf<NewsArticle>()
        while (xml.next() != XmlPullParser.END_DOCUMENT && articles.size < maximum) {
            if (xml.eventType != XmlPullParser.START_TAG) continue
            when (xml.name) {
                "title" -> if (xml.depth == channelDepth + 1) {
                    val title = plain(xml.readElementText()).take(200)
                    if (feedName.isBlank()) feedName = title
                }
                "language" -> if (xml.depth == channelDepth + 1 && language.isBlank()) {
                    language = xml.readElementText().trim().take(32)
                }
                "item", "entry" -> if (xml.depth == entryDepth) {
                    readArticle(xml, base, feedName.ifBlank { base.host }, language)?.let(articles::add)
                }
            }
        }
        return NewsSource(feedName.ifBlank { base.host }, base.toString(), language = language) to articles
    }

    private fun readArticle(xml: XmlPullParser, base: HttpUrl, source: String, language: String): NewsArticle? {
        val start = xml.depth
        var title = ""
        var link: HttpUrl? = null
        var description = ""
        while (true) {
            val event = xml.next()
            if (event == XmlPullParser.END_TAG && xml.depth == start) break
            if (event == XmlPullParser.END_DOCUMENT) return null
            if (event != XmlPullParser.START_TAG || xml.depth != start + 1) continue
            when (xml.name) {
                "title" -> title = plain(xml.readElementText()).take(600)
                "link" -> if (link == null && xml.getAttributeValue(null, "rel").orEmpty() in setOf("", "alternate")) {
                    link = resolve(base, xml.getAttributeValue(null, "href") ?: xml.readElementText())
                }
                "description", "summary", "content", "encoded" -> if (description.isBlank()) {
                    description = plain(xml.readElementText()).take(500)
                }
            }
        }
        return link?.takeIf { title.isNotBlank() }?.let {
            NewsArticle(title, it.toString(), source, description, language)
        }
    }

    fun importOpml(input: InputStream): List<NewsSource> {
        val bytes = input.buffered().let { stream ->
            val buffer = java.io.ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            while (true) {
                val count = stream.read(chunk)
                if (count < 0) break
                require(buffer.size() + count <= LIMIT)
                buffer.write(chunk, 0, count)
            }
            buffer.toByteArray()
        }
        val xml = Xml.newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
            setInput(bytes.inputStream(), null)
            nextTag()
        }
        require(xml.name.equals("opml", ignoreCase = true))
        val sources = mutableListOf<NewsSource>()
        while (xml.next() != XmlPullParser.END_DOCUMENT && sources.size < 1000) {
            if (xml.eventType != XmlPullParser.START_TAG || xml.name != "outline") continue
            val url = secureUrl(xml.getAttributeValue(null, "xmlUrl").orEmpty()) ?: continue
            val name = xml.getAttributeValue(null, "title") ?: xml.getAttributeValue(null, "text")
            sources.add(NewsSource(name?.take(200)?.ifBlank { url.host } ?: url.host, url.toString()))
        }
        return sources.distinctBy { it.url }
    }

    fun exportOpml(output: OutputStream, sources: List<NewsSource>) {
        val xml = Xml.newSerializer().apply { setOutput(output, "UTF-8") }
        xml.startDocument("UTF-8", true)
        xml.startTag(null, "opml").attribute(null, "version", "2.0")
        xml.startTag(null, "head").startTag(null, "title").text("Velunara").endTag(null, "title").endTag(null, "head")
        xml.startTag(null, "body")
        sources.forEach {
            xml.startTag(null, "outline").attribute(null, "type", "rss")
                .attribute(null, "text", it.name).attribute(null, "xmlUrl", it.url).endTag(null, "outline")
        }
        xml.endTag(null, "body").endTag(null, "opml")
        xml.endDocument()
    }
}
