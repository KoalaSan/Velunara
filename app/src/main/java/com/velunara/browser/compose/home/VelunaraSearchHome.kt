package com.velunara.browser.compose.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.net.Uri
import android.text.TextUtils
import android.util.Base64
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.engine.gecko.VelunaraEngineBridge
import com.velunara.browser.engine.gecko.VelunaraGeckoRuntime
import com.velunara.browser.ui.components.getCustomSearchEngines
import com.velunara.browser.ui.components.getStandardSearchEngines
import com.velunara.browser.ui.components.rememberReduceMotion
import com.velunara.browser.ui.glass.GeckoGlassBackend
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.view.VelunaraToast
import java.net.URI
import java.security.MessageDigest
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.WebRequestError

private const val ASSETS = "velunara_search"
private const val ACTION_HOST = "velunara-search.invalid"
private const val MAX_QUERY_LENGTH = 4096
private const val OTHER_ENGINE = "default"
private const val LEGACY_CUSTOM_ENGINE = "custom"
private const val JS_PREF = "sp_javascript"
private const val PROFILE_JS_PREF = "profileStandard_javascript"
private val engineKeys = setOf(
    "sp_search_engine", "searchEngineSwitch", "sp_search_engine_custom", "sp_search_customSearches"
)

@Composable
internal fun VelunaraSearchHomeLegacy(
    onSearch: (String) -> Unit,
    onOpenBookmarks: () -> Unit,
    fallback: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val language = resources.configuration.locales[0].toLanguageTag()
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    var selectedEngine by remember(prefs) { mutableStateOf(readSelectedEngine(context, prefs)) }
    var javaScriptEnabled by remember(prefs) { mutableStateOf(isJavaScriptEnabled(prefs)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key in engineKeys) selectedEngine = readSelectedEngine(context, prefs)
            if (key == null || key == JS_PREF || key == PROFILE_JS_PREF) {
                javaScriptEnabled = isJavaScriptEnabled(prefs)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5
    val fontScale = LocalDensity.current.fontScale
    val style = """
        :root {
          color-scheme: ${if (dark) "dark" else "light"};
          font-size: ${(fontScale * 100).toInt()}%;
          --bg: ${colors.background.css()};
          --panel: ${colors.surfaceContainerHigh.css()};
          --text: ${colors.onSurface.css()};
          --muted: ${colors.onSurfaceVariant.css()};
          --border: ${colors.outline.css()};
          --accent: ${colors.primary.css()};
          --on-accent: ${colors.onPrimary.css()};
          --halo: ${colors.primary.css()}26;
        }
    """.trimIndent()
    val showMotion = !rememberReduceMotion()
    val copy = SearchCopy(
        language = language,
        placeholder = resources.getString(R.string.ui_search_or_type_url_2),
        search = resources.getString(R.string.ui_search),
        engine = resources.getString(R.string.ui_search_engine),
        defaultEngine = resources.getString(
            if (selectedEngine == LEGACY_CUSTOM_ENGINE) R.string.home_search_custom_engine
            else R.string.home_search_default_engine
        ),
        mode = resources.getString(R.string.home_search_external_results, providerName(context, selectedEngine)),
        bookmarks = resources.getString(R.string.ui_bookmarks),
        omnibox = resources.getString(R.string.ui_search_suggestions),
    )
    val assets = remember(context) { runCatching { SearchAssets(context) }.getOrNull() }
    var failed by remember { mutableStateOf(false) }
    val submit by rememberUpdatedState(onSearch)
    val bookmarks by rememberUpdatedState(onOpenBookmarks)

    if (failed || assets == null || !javaScriptEnabled) {
        fallback()
        return
    }

    AndroidView(
        modifier = Modifier.fillMaxWidth()
            .height((230 * fontScale.coerceAtLeast(1f)).dp)
            .clip(RoundedCornerShape(24.dp)),
        factory = { ctx ->
            SearchView(ctx, assets).apply {
                onFailure = { failed = true }
                onBookmarks = { bookmarks() }
                onOmnibox = { submit("") }
                onEngine = { engine ->
                    if (engine != readSelectedEngine(context, prefs)) {
                        VelunaraBrowserUtils.setDefaultSearchEngine(prefs, engine)
                    }
                }
                onSubmit = { raw ->
                    val target = VelunaraBrowserUtils.queryWrapper(ctx, raw)
                    val webUri = runCatching { URI(target) }.getOrNull()
                    if (webUri?.scheme?.lowercase() in setOf("https", "http") &&
                        webUri?.host != null && webUri.userInfo == null
                    ) {
                        submit(target)
                    } else {
                        VelunaraToast.show(ctx, ctx.getString(R.string.home_search_web_addresses_only))
                    }
                }
            }
        },
        update = { it.show(SearchPage(selectedEngine, style, showMotion, copy)) },
        onRelease = SearchView::release,
    )
}

private fun isJavaScriptEnabled(prefs: SharedPreferences): Boolean =
    prefs.getBoolean(JS_PREF, prefs.getBoolean(PROFILE_JS_PREF, true))

private fun readSelectedEngine(context: Context, prefs: SharedPreferences): String {
    val hasLegacyOverride = !prefs.getString("sp_search_customSearches", "").isNullOrEmpty() ||
        (prefs.getBoolean("searchEngineSwitch", false) &&
            !prefs.getString("sp_search_engine_custom", "").isNullOrEmpty())
    if (hasLegacyOverride) return LEGACY_CUSTOM_ENGINE

    val index = prefs.getString("sp_search_engine", "0") ?: "0"
    return index.takeIf { value -> allProviders(context).any { it.index.toString() == value } } ?: OTHER_ENGINE
}

private fun allProviders(context: Context) = getStandardSearchEngines(context) + getCustomSearchEngines(context)

private fun providerName(context: Context, id: String): String =
    allProviders(context).firstOrNull { it.index.toString() == id }?.name
        ?: context.getString(
            if (id == LEGACY_CUSTOM_ENGINE) R.string.home_search_custom_engine
            else R.string.home_search_default_engine
        )

private fun Color.css(): String = "#" + (toArgb() and 0xffffff).toString(16).padStart(6, '0')

private data class SearchCopy(
    val language: String,
    val placeholder: String,
    val search: String,
    val engine: String,
    val defaultEngine: String,
    val bookmarks: String,
    val omnibox: String,
    val mode: String,
)

private data class SearchPage(val engine: String, val colors: String, val motion: Boolean, val copy: SearchCopy)

private class SearchAssets(private val context: Context) {
    private val template = context.assets.open("$ASSETS/index.html").bufferedReader().use { it.readText() }
    private val css = context.assets.open("$ASSETS/styles.css").bufferedReader().use { it.readText() }
    private val script = context.assets.open("$ASSETS/script.js").bufferedReader().use { it.readText() }
    private val mark = context.assets.open("$ASSETS/assets/velunara-mark.svg").use {
        "data:image/svg+xml;base64," + Base64.encodeToString(it.readBytes(), Base64.NO_WRAP)
    }

    private val providers = allProviders(context)

    fun isProviderId(id: String): Boolean = providers.any { it.index.toString() == id }

    fun document(page: SearchPage): String {
        val stylesheet = css.replace("{{colors}}", page.colors)
        val options = buildString {
            if (page.engine == OTHER_ENGINE || page.engine == LEGACY_CUSTOM_ENGINE) {
                append("<option selected disabled value=\"default\">")
                append(TextUtils.htmlEncode(page.copy.defaultEngine))
                append("</option>")
            }
            providers.forEach { engine ->
                val id = engine.index.toString()
                val selected = if (id == page.engine) " selected" else ""
                append("<option value=\"$id\"$selected>${TextUtils.htmlEncode(engine.name)}</option>")
            }
        }
        val html = template
            .replace("{{language}}", TextUtils.htmlEncode(page.copy.language))
            .replace("<html ", "<html data-motion=\"${page.motion}\" ")
            .replace("{{placeholder}}", TextUtils.htmlEncode(page.copy.placeholder))
            .replace("{{searchLabel}}", TextUtils.htmlEncode(page.copy.search))
            .replace("{{engineLabel}}", TextUtils.htmlEncode(page.copy.engine))
            .replace("{{bookmarksLabel}}", TextUtils.htmlEncode(page.copy.bookmarks))
            .replace("{{omniboxLabel}}", TextUtils.htmlEncode(page.copy.omnibox))
            .replace("{{mode}}", TextUtils.htmlEncode(page.copy.mode))
            .replace("{{engineOptions}}", options)
            .replace("{{mark}}", mark)
            .replace("{{styleHash}}", hash(stylesheet))
            .replace("{{scriptHash}}", hash(script))
            .replace("{{styles}}", stylesheet)
            .replace("{{script}}", script)
        return "data:text/html;base64," + Base64.encodeToString(html.toByteArray(), Base64.NO_WRAP)
    }

    private fun hash(value: String): String =
        Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(value.toByteArray()), Base64.NO_WRAP)
}

/** A local-only Gecko surface. Web navigation is performed by the existing browser tab. */
private class SearchView(context: Context, private val assets: SearchAssets) : GeckoView(context) {
    var onFailure: () -> Unit = {}
    var onBookmarks: () -> Unit = {}
    var onOmnibox: () -> Unit = {}
    var onEngine: (String) -> Unit = {}
    var onSubmit: (String) -> Unit = {}

    private var page: SearchPage? = null
    private var document: String? = null
    private val localSession = GeckoSession(
        GeckoSessionSettings.Builder()
            .usePrivateMode(true)
            .allowJavascript(true)
            .fullAccessibilityTree(true)
            .build()
    )

    init {
        localSession.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest,
            ): GeckoResult<AllowOrDeny> {
                if (request.isDirectNavigation && request.uri == document) {
                    return GeckoResult.fromValue(AllowOrDeny.ALLOW)
                }
                if (!request.isDirectNavigation && !request.isRedirect && request.triggerUri == null &&
                    request.target == GeckoSession.NavigationDelegate.TARGET_WINDOW_CURRENT
                ) {
                    val uri = Uri.parse(request.uri)
                    if (uri.scheme == "https" && uri.encodedAuthority == ACTION_HOST) {
                        post { if (localSession.isOpen) handleAction(uri) }
                    }
                }
                return GeckoResult.fromValue(AllowOrDeny.DENY)
            }

            override fun onSubframeLoadRequest(
                session: GeckoSession,
                request: GeckoSession.NavigationDelegate.LoadRequest,
            ): GeckoResult<AllowOrDeny> = GeckoResult.fromValue(AllowOrDeny.DENY)

            override fun onLoadError(
                session: GeckoSession,
                uri: String?,
                error: WebRequestError,
            ): GeckoResult<String>? {
                if (uri == document) post { onFailure() }
                return null
            }
        }
        val choices = VelunaraEngineBridge.createPromptDelegate(
            session = localSession,
            context = context.applicationContext,
            sp = PreferenceManager.getDefaultSharedPreferences(context),
            incognitoProvider = { true },
            activityProvider = {
                generateSequence(context) { (it as? ContextWrapper)?.baseContext }
                    .filterIsInstance<Activity>().firstOrNull()
            },
        )
        localSession.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onChoicePrompt(
                session: GeckoSession,
                prompt: GeckoSession.PromptDelegate.ChoicePrompt,
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse>? =
                choices.onChoicePrompt(session, prompt)
        }
        localSession.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onCrash(session: GeckoSession) { post { onFailure() } }
            override fun onKill(session: GeckoSession) { post { onFailure() } }
        }
    }

    fun show(nextPage: SearchPage) {
        if (page == nextPage) return
        try {
            if (!localSession.isOpen) {
                GeckoGlassBackend.useTextureView(this)
                localSession.open(VelunaraGeckoRuntime.getOrCreate(context))
                setSession(localSession)
            }
            page = nextPage
            val uri = assets.document(nextPage)
            document = uri
            localSession.loadUri(uri)
        } catch (_: RuntimeException) {
            post { onFailure() }
        }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (localSession.isOpen) localSession.setActive(isVisible)
    }

    fun release() {
        document = null
        releaseSession()
        if (localSession.isOpen) localSession.close()
    }

    private fun handleAction(uri: Uri) {
        val engine = uri.getQueryParameter("id")?.takeIf(assets::isProviderId)
        when (uri.path) {
            "/bookmarks" -> onBookmarks()
            "/omnibox" -> onOmnibox()
            "/engine" -> engine?.let(::selectEngine)
            "/submit" -> {
                val query = uri.getQueryParameter("q")?.trim().orEmpty()
                if (query.isEmpty() || query.length > MAX_QUERY_LENGTH) return
                engine?.let(::selectEngine)
                onSubmit(query)
            }
        }
    }

    private fun selectEngine(engine: String) {
        page = page?.copy(engine = engine)
        onEngine(engine)
    }
}
