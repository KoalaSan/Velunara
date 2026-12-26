package com.velunara.browser.unit

import android.content.Context
import com.velunara.browser.VelunaraApplication
import com.velunara.browser.engine.gecko.VelunaraGeckoRuntime
import org.mozilla.geckoview.StorageController
import java.io.File
import java.util.concurrent.Executors

/**
 * BrowsingDataManager: GeckoView-aligned browsing data cleaner.
 * Manages cache, cookies, DOM storages, permissions, and session cleanup
 * via GeckoView StorageController.
 */
object BrowsingDataManager {

    @Deprecated("No-op for GeckoView engine")
    @JvmStatic
    fun configureWebSettings(webView: Any?, isIncognito: Boolean) {
        // No-op for GeckoView engine
    }

    @JvmStatic
    fun clearWebStorage() {
        try {
            val ctx = VelunaraApplication.getInstance()
            if (ctx != null) {
                VelunaraGeckoRuntime.clearData(
                    ctx,
                    StorageController.ClearFlags.DOM_STORAGES
                )
            }
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun clearAutofillData(context: Context?) {
        if (context == null) return
        try {
            VelunaraGeckoRuntime.clearData(
                context,
                StorageController.ClearFlags.AUTH_SESSIONS
            )
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun clearCache(context: Context?) {
        if (context == null) return
        VelunaraCacheManager.clearCache(context, VelunaraCacheManager.Flags.ALL_CACHES, null)
    }

    @JvmStatic
    fun clearCookies(context: Context?) {
        if (context == null) return
        VelunaraCacheManager.clearCache(context, VelunaraCacheManager.Flags.COOKIES, null)
    }

    @JvmStatic
    fun clearPermissions(context: Context?) {
        try {
            val appCtx = context ?: VelunaraApplication.getInstance()
            if (appCtx != null) {
                VelunaraGeckoRuntime.clearData(
                    appCtx,
                    StorageController.ClearFlags.PERMISSIONS
                )
            }
        } catch (_: Throwable) {}
    }

    @JvmStatic
    fun clearBrowsingDataAsync(
        context: Context?,
        cache: Boolean,
        cookies: Boolean,
        webStorage: Boolean,
        autofill: Boolean,
        permissions: Boolean,
        onCompleted: Runnable?
    ) {
        if (context == null) {
            onCompleted?.run()
            return
        }
        var flags = 0L
        if (cache) flags = flags or VelunaraCacheManager.Flags.ALL_CACHES
        if (cookies) flags = flags or VelunaraCacheManager.Flags.COOKIES
        if (webStorage) flags = flags or VelunaraCacheManager.Flags.DOM_WEB_STORAGE or VelunaraCacheManager.Flags.SITE_SETTINGS
        if (autofill) flags = flags or VelunaraCacheManager.Flags.AUTH_SESSIONS
        if (permissions) flags = flags or VelunaraCacheManager.Flags.PERMISSIONS

        VelunaraCacheManager.clearCache(context, flags, onCompleted)
    }

    @Deprecated("Legacy WebView overload")
    @JvmStatic
    fun clearBrowsingDataAsync(
        context: Context?,
        webView: Any?,
        cache: Boolean,
        cookies: Boolean,
        webStorage: Boolean,
        autofill: Boolean,
        permissions: Boolean,
        onCompleted: Runnable?
    ) {
        clearBrowsingDataAsync(context, cache, cookies, webStorage, autofill, permissions, onCompleted)
    }

    @JvmStatic
    fun deleteDirContents(dir: File?) {
        VelunaraCacheManager.deleteDirContents(dir)
    }
}
