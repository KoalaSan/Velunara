package com.velunara.browser.download

import android.content.Context
import com.velunara.browser.compose.downloads.VelunaraFetchDownloadBridge
import com.velunara.browser.engine.gecko.VelunaraEngineStore
import com.velunara.browser.engine.gecko.VelunaraGeckoRuntime
import com.velunara.browser.unit.VelunaraAndroidUtils
import com.velunara.browser.view.VelunaraToast
import mozilla.components.browser.state.action.ContentAction
import mozilla.components.browser.state.state.content.DownloadState
import mozilla.components.browser.state.store.BrowserStore

/**
 * Turns "a tab reported a download" into the Velunara confirmation sheet and then a real download.
 *
 * Tabs are GeckoEngineSession-based. When Gecko reports an external response, the session does
 * not call any Velunara code: it dispatches `ContentAction.UpdateDownloadAction`, which leaves the
 * download in `tab.content.download`. Nothing used to read that field (there is no
 * DownloadsFeature), so tapping a download link did nothing. This observer is that missing piece,
 * in the same role as Fenix's DownloadsFeature, but with Velunara's own confirmation dialog:
 *
 *  1. read `content.download` of the selected tab,
 *  2. consume it (so it never fires twice),
 *  3. extensions and torrents/magnets go to their handlers,
 *  4. everything else shows [com.velunara.browser.ui.components.VelunaraDownloadDialogBridge] and then
 *     goes to [VelunaraDownloadRouter] (http/https) or straight to Mozilla's manager (blob:/data:,
 *     whose bytes live in the original [DownloadState]).
 */
object VelunaraDownloadPromptObserver {

    @Volatile
    private var started = false
    private val handledIds = java.util.Collections.synchronizedSet(LinkedHashSet<String>())

    @JvmStatic
    fun start(context: Context) {
        if (started) return
        synchronized(this) {
            if (started) return
            val appContext = context.applicationContext
            val store = VelunaraEngineStore.getStore(appContext)
            store.observeManually { state ->
                val selected = state.tabs.firstOrNull { it.id == state.selectedTabId }
                if (selected?.content?.download != null) {
                    handle(appContext, store, selected.id, selected.content.download!!)
                }
                for (tab in state.tabs) {
                    if (tab.id != state.selectedTabId && tab.content.download != null) {
                        handle(appContext, store, tab.id, tab.content.download!!)
                    }
                }
            }.resume()
            started = true
        }
    }

    private fun handle(appContext: Context, store: BrowserStore, tabId: String, download: DownloadState) {
        // Nothing can be shown without a foreground activity; leave the download in the tab state
        // and look at it again on the next store emission.
        val activity = VelunaraGeckoRuntime.getForegroundActivity() ?: return
        synchronized(handledIds) {
            if (!handledIds.add(download.id)) return
            if (handledIds.size > 200) {
                handledIds.iterator().let { it.next(); it.remove() }
            }
        }

        val url = download.url
        val mimeType = download.contentType
        val contentLength = download.contentLength ?: 0L
        val contentDisposition = download.fileName?.takeIf { it.isNotBlank() }
            ?.let { "attachment; filename=\"" + it.replace("\"", "") + "\"" }
        val resolvedName = VelunaraAndroidUtils.resolveFileName(url, contentDisposition, mimeType)

        activity.runOnUiThread {
            if (activity.isFinishing || activity.isDestroyed) {
                synchronized(handledIds) { handledIds.remove(download.id) }
                return@runOnUiThread
            }
            store.dispatch(ContentAction.ConsumeDownloadAction(tabId, download.id))
            try {
                if (isExtension(url, mimeType)) {
                    com.velunara.browser.ui.components.VelunaraExpressivePromptBridge.showConfirm(
                        activity,
                        "Install Extension?",
                        "Download and install Firefox extension \"$resolvedName\"?",
                        onConfirm = {
                            com.velunara.browser.extensions.VelunaraExtensionManager.install(url) { success, message ->
                                VelunaraToast.show(activity, message ?: if (success) "Extension installed" else "Extension installation failed")
                            }
                        },
                        onCancel = {
                            synchronized(handledIds) { handledIds.remove(download.id) }
                        }
                    )
                    return@runOnUiThread
                }
                if (com.velunara.browser.torrent.VelunaraTorrentEngineManager.handleTorrentOrMagnet(activity, url, resolvedName, mimeType)) {
                    return@runOnUiThread
                }

                val isStream = url.startsWith("blob:", ignoreCase = true) || url.startsWith("data:", ignoreCase = true)
                val startDownload: (String) -> Unit = { confirmedName ->
                    val finalName = confirmedName.ifBlank { resolvedName }
                    if (isStream) {
                        // The payload is inside the original state; hand it over unchanged.
                        VelunaraFetchDownloadBridge.enqueueStoreDownload(appContext, download, finalName)
                    } else {
                        VelunaraDownloadRouter.download(
                            context = activity,
                            url = url,
                            fileName = finalName,
                            mimeType = mimeType,
                            referrerUrl = download.referrerUrl,
                            isPrivate = download.private,
                            userAgent = download.userAgent
                        )
                    }
                }

                if (download.skipConfirmation) {
                    startDownload(resolvedName)
                } else {
                    com.velunara.browser.ui.components.VelunaraDownloadDialogBridge.showDownloadConfirmation(
                        context = activity,
                        url = url,
                        contentDisposition = contentDisposition,
                        mimeType = mimeType,
                        contentLength = contentLength,
                        referrerUrl = download.referrerUrl,
                        isPrivate = download.private,
                        onCancel = { synchronized(handledIds) { handledIds.remove(download.id) } },
                        onConfirmDownload = startDownload
                    )
                }
            } catch (t: Throwable) {
                android.util.Log.e("VelunaraDownloadPrompt", "Failed to handle download for $url", t)
                VelunaraFetchDownloadBridge.notifyFailure(appContext, com.velunara.browser.compose.downloads.DownloadFailure.START_FAILED)
            }
        }
    }

    private fun isExtension(url: String, mimeType: String?): Boolean {
        val path = runCatching { android.net.Uri.parse(url).path }.getOrNull()
        return path?.endsWith(".xpi", ignoreCase = true) == true ||
            mimeType?.contains("application/x-xpinstall", ignoreCase = true) == true
    }
}
