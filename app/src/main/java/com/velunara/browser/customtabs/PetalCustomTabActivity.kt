package com.velunara.browser.customtabs

import com.velunara.browser.ui.components.VelunaraSpring
import com.velunara.browser.ui.theme.VelunaraText

import com.velunara.browser.ui.theme.ExpressiveButtonShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import org.mozilla.geckoview.WebRequestError
import com.velunara.browser.engine.gecko.VelunaraEngineStore
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import com.velunara.browser.ui.containment.VelunaraAlertDialog
import com.velunara.browser.ui.kit.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.browser.VelunaraTabViewController
import com.velunara.browser.compose.composable.VelunaraRefreshBarState
import com.velunara.browser.ui.components.VelunaraPullRefreshIndicator
import com.velunara.browser.ui.components.VelunaraPullRefreshNativeTheme
import com.velunara.browser.ui.containment.isLiquidGlassEnabled
import com.velunara.browser.ui.containment.liquidGlassChrome
import com.velunara.browser.ui.containment.velunaraGroupSurfaceColor
import com.velunara.browser.ui.theme.ColorStyle
import com.velunara.browser.ui.theme.VelunaraExpressiveTheme
import com.velunara.browser.ui.theme.defaultPaletteId
import com.velunara.browser.ui.theme.isDynamicColorSupported
import com.velunara.browser.view.VelunaraToast

/**
 * VelunaraCustomTabActivity
 * Standalone Activity handling incoming Custom Tabs [Intent.ACTION_VIEW] intents,
 * implemented to Mozilla Firefox Fenix (`feature-customtabs`) specification with
 * full Material 3 Expressive UI and live Liquid Glass support.
 */
class VelunaraCustomTabActivity : ComponentActivity() {

    private var tabSurface: VelunaraTabViewController? = null
    private var tabContainer: FrameLayout? = null
    private var sessionFailed = false
    private var currentUrlState by mutableStateOf("about:blank")
    private var currentTitleState by mutableStateOf("")
    private var isSecureState by mutableStateOf<Boolean?>(null)
    private var loadError by mutableStateOf<Int?>(null)
    private var loading by mutableStateOf(true)
    private var progressState by mutableStateOf(0)
    private var isDesktopModeState by mutableStateOf(false)

    // Pull-to-refresh state matching MainActivity's VelunaraRefreshBarState
    private val refreshState = VelunaraRefreshBarState()

    // CustomTabsIntent customizations
    private var customToolbarColor by mutableStateOf<Color?>(null)
    private var customCloseButtonBitmap by mutableStateOf<Bitmap?>(null)
    private var isIncognitoCustomTab: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetUrl = webUrl(savedInstanceState?.getString(STATE_URL)) ?: webUrl(intent.dataString)
        if (targetUrl == null) {
            finish()
            return
        }
        parseCustomTabsIntentExtras(intent)
        if (!PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean("sp_custom_tabs_enabled", true)) {
            currentUrlState = targetUrl
            openInVelunaraBrowser()
            return
        }

        com.velunara.browser.unit.VelunaraAndroidUtils.initTheme(this)
        if (isIncognitoCustomTab) {
            com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager.enableIncognitoSecurity(this)
        }
        currentUrlState = targetUrl

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val gv = tabSurface
                if (gv == null) finish() else gv.processBackPressed { finish() }
            }
        })

        setContent {
            val sp = remember { PreferenceManager.getDefaultSharedPreferences(this@VelunaraCustomTabActivity) }
            val styleName = sp.getString("sp_color_style", "TONAL_SPOT") ?: "TONAL_SPOT"
            val paletteId = sp.getString("sp_palette_id", defaultPaletteId) ?: defaultPaletteId
            val isAmoled = sp.getBoolean("sp_amoled", false)
            val dynamicColor = sp.getBoolean("useDynamicColor", isDynamicColorSupported)

            val fontState = com.velunara.browser.ui.theme.rememberFontState()
            val colorStyle = remember(styleName) {
                try { ColorStyle.valueOf(styleName) } catch (_: Exception) { ColorStyle.TONAL_SPOT }
            }

            VelunaraExpressiveTheme(
                dynamicColor = dynamicColor,
                useAmoled = isAmoled,
                fontState = fontState,
                colorStyle = colorStyle,
                paletteId = paletteId
            ) {
                Scaffold(
                    topBar = {
                        CustomTabTopBar(
                            url = currentUrlState,
                            title = currentTitleState,
                            isSecure = isSecureState,
                            progress = progressState,
                            loading = loading,
                            isDesktopMode = isDesktopModeState,
                            customBgColor = customToolbarColor,
                            customCloseIcon = customCloseButtonBitmap,
                            onClose = { finish() },
                            onToggleDesktop = {
                                val newState = !isDesktopModeState
                                isDesktopModeState = newState
                                tabSurface?.setDesktopMode(newState)
                            },
                            onReload = ::retryOrReload,
                            onShare = { shareCurrentUrl() },
                            onCopyUrl = { copyCurrentUrl() },
                            onOpenInVelunara = { openInVelunaraBrowser() }
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // VelunaraTabViewController is a SwipeRefreshLayout driven by Mozilla's
                        // SwipeRefreshFeature, so it supplies pull-to-refresh and its spinner itself.
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).also {
                                    tabContainer = it
                                    createSurface(it, currentUrlState)
                                }
                            },
                            update = { it.visibility = if (loadError == null) View.VISIBLE else View.INVISIBLE },
                            modifier = Modifier.fillMaxSize()
                        )

                        loadError?.let { error ->
                            Column(
                                modifier = Modifier.align(Alignment.Center)
                                    .padding(horizontal = 24.dp, vertical = 16.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(stringResource(R.string.custom_tab_load_failed), style = VelunaraText.sheetTitle)
                                Text(stringResource(error), style = MaterialTheme.typography.bodyMedium)
                                Button(onClick = ::retryOrReload) {
                                    Text(stringResource(R.string.ui_reload))
                                }
                            }
                        }

                        VelunaraPullRefreshNativeTheme(refreshState.nativeLayout)
                        VelunaraPullRefreshIndicator(
                            isRefreshing = refreshState.isRefreshing,
                            pullProgressProvider = { refreshState.pullProgress },
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }

    private fun createSurface(container: FrameLayout, url: String) {
        releaseSurface()
        resetNavigation(url)
        val (tab, _) = VelunaraEngineStore.createTabSession(
            context = this,
            tabId = "tab_custom_${java.util.UUID.randomUUID()}",
            url = url,
            isIncognito = isIncognitoCustomTab,
            skipLoading = true
        )
        val surface = VelunaraTabViewController(container.context)
        tabSurface = surface
        refreshState.nativeLayout = surface
        surface.onBrowserStateChanged = { state ->
            if (loadError == null) webUrl(state.url)?.let { currentUrlState = it }
            currentTitleState = state.title
            progressState = state.progress
            if (!state.loading) {
                refreshState.isRefreshing = false
                refreshState.pullProgress = 0f
            }
        }
        surface.onPageStarted = { startedUrl ->
            webUrl(startedUrl)?.let(::resetNavigation)
        }
        surface.onPageStopped = { success ->
            loading = false
            if (!success) android.util.Log.d(LOG_TAG, "Gecko reported an unsuccessful page stop")
        }
        surface.onPageSecurityChanged = { secure ->
            if (loadError == null) isSecureState = secure
        }
        surface.onTopLevelLoadError = { failedUrl, error ->
            webUrl(failedUrl)?.let { currentUrlState = it }
            currentTitleState = ""
            isSecureState = null
            loading = false
            loadError = loadErrorMessage(error)
            android.util.Log.w(LOG_TAG, "Navigation failed: category=${error.category} code=${error.code}")
        }
        surface.onSessionFailure = {
            android.util.Log.w(LOG_TAG, "Gecko content session terminated")
            sessionFailed = true
            loadError = R.string.custom_tab_error_session
            loading = false
            isSecureState = null
        }
        surface.onPullProgress = { refreshState.pullProgress = it }
        surface.onRefreshStateChanged = {
            refreshState.isRefreshing = it
            if (!it) refreshState.pullProgress = 0f
        }
        container.addView(surface, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
        ))
        surface.bindTab(tab)
        surface.attachLifecycle(this)
        surface.activate(selectInStore = false)
        if (PreferenceManager.getDefaultSharedPreferences(this).getBoolean("sp_custom_tabs_etp", true)) {
            surface.setTrackingProtection(true)
        }
        surface.loadUrl(url)
    }

    private fun resetNavigation(url: String) {
        currentUrlState = url
        currentTitleState = ""
        isSecureState = null
        loadError = null
        progressState = 0
        loading = true
    }

    private fun releaseSurface() {
        tabSurface?.destroy()
        tabContainer?.removeAllViews()
        tabSurface = null
        refreshState.nativeLayout = null
        sessionFailed = false
    }

    private fun retryOrReload() {
        val surface = tabSurface ?: return
        val url = currentUrlState
        when {
            sessionFailed -> tabContainer?.let { createSurface(it, url) }
            loadError != null -> {
                resetNavigation(url)
                surface.loadUrl(url)
            }
            else -> surface.reload()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val url = webUrl(intent.dataString) ?: return
        setIntent(intent)
        val wasIncognito = isIncognitoCustomTab
        parseCustomTabsIntentExtras(intent)
        if (isIncognitoCustomTab) {
            com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager.enableIncognitoSecurity(this)
        } else {
            com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager.disableIncognitoSecurity(this)
        }
        if (wasIncognito != isIncognitoCustomTab || sessionFailed) {
            tabContainer?.let { createSurface(it, url) }
        } else {
            resetNavigation(url)
            tabSurface?.loadUrl(url)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!isIncognitoCustomTab) outState.putString(STATE_URL, currentUrlState)
    }

    override fun onResume() {
        com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.setForegroundActivity(this)
        if (isIncognitoCustomTab) {
            com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager.enableIncognitoSecurity(this)
        }
        super.onResume()
    }

    override fun onPause() {
        if (com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.getForegroundActivity() === this) {
            com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.setForegroundActivity(null)
        }
        super.onPause()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.handleActivityResult(requestCode, resultCode, data)) {
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onDestroy() {
        releaseSurface()
        tabContainer = null
        super.onDestroy()
    }

    private fun parseCustomTabsIntentExtras(intent: Intent?) {
        if (intent == null) return
        try {
            isIncognitoCustomTab = intent.getBooleanExtra("androidx.browser.customtabs.extra.INCOGNITO", false)
                || intent.getBooleanExtra("org.mozilla.fenix.EXTRA_IS_PRIVATE", false)
                || intent.getBooleanExtra("com.google.android.apps.chrome.EXTRA_OPEN_NEW_INCOGNITO_TAB", false)

            customToolbarColor = if (intent.hasExtra(CustomTabsIntent.EXTRA_TOOLBAR_COLOR)) {
                val colorInt = intent.getIntExtra(CustomTabsIntent.EXTRA_TOOLBAR_COLOR, 0)
                if (colorInt != 0) Color(colorInt) else null
            } else {
                null
            }
            customCloseButtonBitmap = if (intent.hasExtra(CustomTabsIntent.EXTRA_CLOSE_BUTTON_ICON)) {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra<Bitmap>(CustomTabsIntent.EXTRA_CLOSE_BUTTON_ICON)
            } else {
                null
            }
        } catch (_: Throwable) {}
    }

    private fun shareCurrentUrl() {
        val urlToShare = webUrl(currentUrlState) ?: return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, urlToShare)
            putExtra(Intent.EXTRA_SUBJECT, currentTitleState.ifBlank { urlToShare })
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.pref_custom_tabs_share)))
    }

    private fun copyCurrentUrl() {
        val urlToCopy = webUrl(currentUrlState) ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = ClipData.newPlainText("URL", urlToCopy)
        clipboard?.setPrimaryClip(clip)
        VelunaraToast.show(this, getString(R.string.pref_custom_tabs_copied))
    }

    private fun openInVelunaraBrowser() {
        val urlToOpen = webUrl(currentUrlState) ?: return
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(urlToOpen)).apply {
            component = ComponentName(this@VelunaraCustomTabActivity, MainActivity::class.java)
            putExtra("velunara_force_full_browser", true)
            putExtra(com.velunara.browser.activity.VelunaraQuickSearchActivity.EXTRA_OPEN_IN_NEW_TAB, true)
            if (isIncognitoCustomTab) {
                putExtra("com.velunara.browser.extra.OPEN_PRIVATE_TAB", true)
            }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(browserIntent)
        finish()
    }

    companion object {
        private const val LOG_TAG = "VelunaraCustomTab"
        private const val STATE_URL = "custom_tab_url"

        fun webUrl(value: String?): String? {
            val uri = value?.let(Uri::parse) ?: return null
            return value.takeIf {
                (uri.scheme.equals("https", true) || uri.scheme.equals("http", true)) &&
                    !uri.host.isNullOrBlank()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        com.velunara.browser.ui.components.VelunaraRuntimePermissionBridge.handlePermissionsResult(
            requestCode,
            permissions,
            grantResults
        )
    }

    fun showFileChooser(
        filePathCallback: android.webkit.ValueCallback<Array<android.net.Uri>>?,
        fileChooserParams: android.webkit.WebChromeClient.FileChooserParams?
    ) {
        com.velunara.browser.compose.file.VelunaraUploadChooser.show(
            this,
            filePathCallback,
            fileChooserParams
        ) {
            android.util.Log.e("VelunaraCustomTabActivity", "Velunara pickers failed to open")
        }
    }
}

private fun loadErrorMessage(error: WebRequestError): Int = when {
    error.code == WebRequestError.ERROR_UNKNOWN_HOST -> R.string.custom_tab_error_dns
    error.code == WebRequestError.ERROR_NET_TIMEOUT -> R.string.custom_tab_error_timeout
    error.code == WebRequestError.ERROR_REDIRECT_LOOP -> R.string.custom_tab_error_redirect
    error.code == WebRequestError.ERROR_CONTENT_CRASHED -> R.string.custom_tab_error_session
    error.category == WebRequestError.ERROR_CATEGORY_SECURITY -> R.string.custom_tab_error_tls
    error.category == WebRequestError.ERROR_CATEGORY_SAFEBROWSING ||
        error.code == WebRequestError.ERROR_UNSAFE_CONTENT_TYPE -> R.string.custom_tab_error_blocked
    error.category == WebRequestError.ERROR_CATEGORY_NETWORK ||
        error.category == WebRequestError.ERROR_CATEGORY_PROXY -> R.string.custom_tab_error_network
    else -> R.string.custom_tab_error_generic
}

@Composable
private fun CustomTabTopBar(
    url: String,
    title: String,
    isSecure: Boolean?,
    progress: Int,
    loading: Boolean,
    isDesktopMode: Boolean,
    customBgColor: Color?,
    customCloseIcon: Bitmap?,
    onClose: () -> Unit,
    onToggleDesktop: () -> Unit,
    onReload: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onOpenInVelunara: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    var showSecurity by remember { mutableStateOf(false) }
    val securityLabel = stringResource(when (isSecure) {
        true -> R.string.ui_secure_connection
        false -> R.string.ui_insecure_connection
        null -> R.string.custom_tab_security_unknown
    })
    if (showSecurity) {
        VelunaraAlertDialog(
            onDismissRequest = { showSecurity = false },
            title = stringResource(R.string.custom_tab_site_security),
            message = securityLabel,
            confirmText = stringResource(android.R.string.ok),
            onConfirm = { showSecurity = false },
            dismissText = null
        )
    }

    val displayHost = remember(url) {
        try {
            val parsed = Uri.parse(url)
            parsed.host ?: url
        } catch (_: Exception) {
            url
        }
    }

    val isGlass = isLiquidGlassEnabled("sp_liquid_glass_toolbars")
    val sheen = com.velunara.browser.ui.glass.rememberGlassSheen(isGlass)
    val topBarShape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)

    val barColor = if (isGlass) {
        velunaraGroupSurfaceColor()
    } else {
        customBgColor ?: MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = if (isGlass) 10.dp else 0.dp, vertical = if (isGlass) 6.dp else 0.dp)
    ) {
        Surface(
            color = barColor,
            shape = if (isGlass) topBarShape else RectangleShape,
            tonalElevation = if (isGlass) 0.dp else 2.dp,
            shadowElevation = if (isGlass) 0.dp else 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isGlass) {
                        Modifier.liquidGlassChrome(
                            shape = topBarShape,
                            enabled = true,
                            sheenIntensity = sheen,
                            pressFx = false
                        )
                    } else Modifier
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Navigation Close Button
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (customCloseIcon != null) {
                            Image(
                                bitmap = customCloseIcon.asImageBitmap(),
                                contentDescription = stringResource(R.string.ui_close_custom_tab),
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.ui_close_custom_tab),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    // Center: Title & Domain Column (Full flexible width)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp),
                        verticalArrangement = Arrangement.Center
                    ) {
                        val displayTitle = if (title.isNotBlank() && !title.equals("about:blank", ignoreCase = true)) {
                            title
                        } else {
                            displayHost
                        }

                        Text(
                            text = displayTitle,
                            style = VelunaraText.sheetTitleCompact,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(2.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            when {
                                isSecure == true -> Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.ui_secure_connection),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                isSecure == false -> Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = stringResource(R.string.ui_insecure_connection),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = displayHost,
                                style = VelunaraText.caption,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    // Right: Compact "Open in Velunara Browser" Action
                    FilledTonalIconButton(
                        onClick = onOpenInVelunara,
                        shape = ExpressiveButtonShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.ui_open_in_velunara_browser),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    // Overflow Action Menu
                    val menuRotation by animateFloatAsState(
                        targetValue = if (menuExpanded) 180f else 0f,
                        animationSpec = VelunaraSpring.calm(),
                        label = "cct_menu_rot"
                    )

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer { rotationZ = menuRotation }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.ui_more_options),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        com.velunara.browser.ui.containment.VelunaraPopupMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = stringResource(R.string.ui_reload),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onReload()
                                }
                            )
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = stringResource(R.string.ui_share_link),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                }
                            )
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = stringResource(R.string.ui_copy_link),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onCopyUrl()
                                }
                            )
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = stringResource(R.string.custom_tab_site_security),
                                leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    showSecurity = true
                                }
                            )
                            com.velunara.browser.ui.containment.VelunaraMenuDivider()
                            com.velunara.browser.ui.containment.VelunaraPopupMenuItem(
                                text = stringResource(if (isDesktopMode) R.string.custom_tab_mobile_site else R.string.ui_desktop_site),
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isDesktopMode) Icons.Rounded.PhoneAndroid else Icons.Rounded.DesktopWindows,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleDesktop()
                                }
                            )
                        }
                    }
                }

                // Integrated Browser-style Smooth Loading Bar
                val animatedProgress by animateFloatAsState(
                    targetValue = (progress.coerceIn(0, 100)) / 100f,
                    animationSpec = VelunaraSpring.calm(),
                    label = "cctProgress"
                )

                AnimatedVisibility(
                    visible = loading,
                    enter = fadeIn(animationSpec = VelunaraSpring.calm()),
                    exit = fadeOut(animationSpec = VelunaraSpring.calm())
                ) {
                    val indicatorModifier = Modifier.fillMaxWidth().height(2.5.dp)
                    if (progress in 1..99) {
                        LinearProgressIndicator(progress = { animatedProgress }, modifier = indicatorModifier)
                    } else {
                        LinearProgressIndicator(modifier = indicatorModifier)
                    }
                }
            }
        }
    }
}
