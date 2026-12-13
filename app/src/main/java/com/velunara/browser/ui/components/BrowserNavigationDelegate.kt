package com.velunara.browser.ui.components

import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.database.HistoryBookmarkRepository
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.unit.VelunaraBrowserUtils
import com.velunara.browser.view.VelunaraToast

// Kotlin delegate handling navigation, overview tab switching, and Material 3 Expressive overflow menu actions for MainActivity.
object BrowserNavigationDelegate {

    @JvmStatic
    fun showOverflowMenu(activity: MainActivity) {
        val currentController = activity.currentAlbumController
        val currentTab = activity.viewModel.activeTab.value
        val tabSurface = currentController as? com.velunara.browser.browser.VelunaraTabSurface

        val isHome = activity.isVelunaraHomeSurfaceShowing || activity.isCurrentTabHomeOrBlank || VelunaraBrowserUtils.isHomePage(currentTab?.content?.url ?: tabSurface?.url ?: currentController?.url)
        val title = if (isHome) "Velunara Home" else (currentTab?.content?.title ?: tabSurface?.title ?: currentController?.title ?: "")
        val url = if (isHome) "velunara://home" else (currentTab?.content?.url ?: tabSurface?.url ?: currentController?.url ?: "")

        var isBookmarked = false
        if (!isHome && url.isNotEmpty() && !url.equals("about:blank", ignoreCase = true)) {
            val action = HistoryBookmarkRepository(activity)
            action.open(false)
            isBookmarked = action.checkBookmark(url)
            action.close()
        }

        val canGoBack = activity.canBrowserGoBack()
        val profile = com.velunara.browser.engine.gecko.VelunaraEngineBridge.getProfile(activity)
        val prefs = activity.sp ?: PreferenceManager.getDefaultSharedPreferences(activity)
        val isDesktopSite = prefs.getBoolean("sp_desktop_site", false)
        val isAdBlock = prefs.getBoolean("sp_ad_block", prefs.getBoolean("${profile}_adBlock", true))
        val isMediaActive = activity.isMediaPlaying || (activity.customView != null || activity.fullscreenHolder != null || activity.videoView != null)

        VelunaraOverflowBridge.showOverflowMenu(
            activity,
            title,
            url,
            isBookmarked,
            canGoBack,
            isDesktopSite,
            isAdBlock,
            isMediaActive,
            object : VelunaraOverflowMenuActionHandler {
                override fun onGoBack() {
                    activity.performBackNavigation()
                }

                override fun onToggleBookmark() {
                    if (url.isNotEmpty()) {
                        activity.toggleBookmark(title, url)
                    }
                }

                override fun onOpenDownloadsShortcut() {
                    activity.showDownloads()
                }

                override fun onOpenPageInfo() {
                    if (url.isNotEmpty() && activity.fab_menu != null) {
                        activity.showDialogFastToggle(VelunaraAndroidUtils.domain(url), url, activity.fab_menu)
                    }
                }

                override fun onReload() {
                    activity.reloadCurrentBrowserTab()
                }

                override fun onToggleDesktopSite(enabled: Boolean) {
                    prefs.edit()
                        .putBoolean("sp_desktop_site", enabled)
                        .putBoolean("${profile}_desktop", enabled)
                        .putBoolean("profileStandard_desktop", enabled)
                        .apply()
                    activity.viewModel.toggleDesktopMode(enabled)
                    VelunaraToast.show(activity, if (enabled) "Desktop site requested" else "Mobile site requested")
                }

                override fun onToggleAdBlock(enabled: Boolean) {
                    prefs.edit()
                        .putBoolean("sp_ad_block", enabled)
                        .putBoolean("${profile}_adBlock", enabled)
                        .putBoolean("profileStandard_adBlock", enabled)
                        .apply()
                    activity.reloadCurrentBrowserTab()
                    VelunaraToast.show(activity, if (enabled) "AdBlocker Enabled" else "AdBlocker Disabled")
                }

                override fun onNewTab() {
                    activity.addAlbum(activity.getString(R.string.app_name), prefs.getString("favoriteURL", "about:blank") ?: "about:blank", true)
                }

                override fun onNewIncognitoTab() {
                    activity.addAlbum("Incognito Tab", prefs.getString("favoriteURL", "about:blank") ?: "about:blank", true, true)
                    VelunaraToast.show(activity, activity.getString(R.string.ui_opened_incognito_tab))
                }

                override fun onOpenHistory() {
                    activity.showHistoryScreen()
                }

                override fun onDeleteBrowsingData() {
                    activity.showDeleteScreen()
                }

                override fun onOpenDownloads() {
                    activity.showDownloads()
                }

                override fun onOpenBookmarks() {
                    activity.showBookmarksPage()
                }

                override fun onInstallPwa() {
                    activity.installPwaShortcut()
                }

                override fun onSearchOnSite() {
                    activity.searchOnSite()
                }

                override fun onShowReadingMode() {
                    activity.showReaderMode()
                }

                override fun onPrintPdf() {
                    try {
                        activity.createWebPrintJob(null)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                override fun onSavePage() {
                    try {
                        activity.savePageOffline()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                override fun onShareLink() {
                    if (url.isNotEmpty()) {
                        activity.shareLink(title, url)
                    }
                }

                override fun onCopyCleanLink() {
                    if (url.isNotEmpty()) {
                        val cleanUrl = VelunaraBrowserUtils.cleanTrackingParams(url)
                        val clipboard = activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("Clean URL", cleanUrl)
                        clipboard?.setPrimaryClip(clip)
                        VelunaraToast.show(activity, activity.getString(R.string.ui_clean_url_copied))
                    }
                }

                override fun onOpenShieldHud() {
                    VelunaraPrivacyShieldSheet.show(activity, url) { enabled ->
                        onToggleAdBlock(enabled)
                    }
                }

                override fun onViewSource() {
                    if (url.isNotEmpty()) {
                        val sourceUrl = if (url.startsWith("view-source:")) url else "view-source:$url"
                        activity.viewModel.loadUrl(sourceUrl)
                    }
                }

                override fun onOpenSettings() {
                    activity.openSettingsScreen()
                }

                override fun onOpenVelunaraAi() {
                    VelunaraAiSearchBridge.showAiSearchResult(activity, "")
                }

                override fun onOpenExtensions() {
                    activity.showExtensionsScreen()
                }

                override fun onOpenExtensionsMenu() {
                    com.velunara.browser.compose.extensions.VelunaraExtensionsMenuSheet.show(activity, url) {
                        activity.showExtensionsScreen()
                    }
                }

                override fun onOpenExtensionAction(extensionId: String) {
                    // The overflow menu is a separate android.app.Dialog window. It must be
                    // fully gone before we trigger the popup, or the extension popup view
                    // gets added to the Activity's decor while the Dialog window still has
                    // focus above it and never becomes visible/touchable.
                    activity.window.decorView.post {
                        com.velunara.browser.extensions.VelunaraExtensionManager.triggerBrowserAction(extensionId, activity)
                    }
                }

                override fun onOpenExtensionSettings(extensionId: String) {
                    activity.window.decorView.post {
                        com.velunara.browser.extensions.VelunaraExtensionManager.openOptionsPage(extensionId, activity)
                    }
                }

                override fun onOpenDevConsole() {
                    val composeView = androidx.compose.ui.platform.ComposeView(activity).apply {
                        setViewTreeLifecycleOwner(activity)
                        setViewTreeViewModelStoreOwner(activity)
                        setViewTreeSavedStateRegistryOwner(activity)
                        setContent {
                            com.velunara.browser.ui.theme.VelunaraExpressiveTheme {
                                com.velunara.browser.tools.VelunaraDevConsoleSheet(
                                    onExecuteScript = { script, callback ->
                                        activity.evaluateJavascriptInActiveTab(script) { result ->
                                            callback(result ?: "undefined")
                                        }
                                    },
                                    onDismissRequest = {
                                        (parent as? android.view.ViewGroup)?.removeView(this)
                                    }
                                )
                            }
                        }
                    }
                    val decor = activity.window.decorView as? android.view.ViewGroup
                    decor?.addView(composeView)
                }

                override fun onOpenSafeLocker() {
                    activity.showSafeLocker()
                }

                override fun onOpenQuickTools() {
                    activity.showQuickTools()
                }

                override fun onTriggerMediaMode() {
                    val isPipSupported = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
                    val isBgPlayEnabled = prefs.getBoolean("sp_background_play", false)

                    // This is an explicit user action. Auto-PiP controls only
                    // automatic entry when minimizing the app and must not block
                    // the manual PiP command from the overflow menu.
                    if (isPipSupported) {
                        activity.triggerSystemPipMode()
                    } else if (isBgPlayEnabled) {
                        VelunaraToast.show(activity, activity.getString(R.string.ui_background_media_active))
                    } else {
                        VelunaraToast.show(activity, activity.getString(R.string.ui_enable_auto_pip_hint))
                    }
                }
            }
        )
    }
}
