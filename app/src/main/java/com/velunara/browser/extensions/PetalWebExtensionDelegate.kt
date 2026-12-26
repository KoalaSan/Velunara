package com.velunara.browser.extensions

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.engine.gecko.VelunaraEngineStore
import mozilla.components.browser.state.action.TabListAction
import mozilla.components.concept.engine.EngineSession
import mozilla.components.concept.engine.webextension.Action
import mozilla.components.concept.engine.webextension.PermissionPromptResponse
import mozilla.components.concept.engine.webextension.WebExtension
import mozilla.components.concept.engine.webextension.WebExtensionDelegate

/**
 * VelunaraWebExtensionDelegate
 * Velunara's Mozilla Android Components [WebExtensionDelegate].
 *
 * It is registered through [VelunaraEngineStore.getStore], next to `WebExtensionSupport`, so every
 * Gecko extension event reaches both: `WebExtensionSupport` keeps `BrowserState.extensions` and
 * `TabSessionState.extensionState` current, and this class owns what only Velunara can do:
 *  - install / update permission prompts as Velunara Compose dialogs ([VelunaraExtensionManager.pendingPrompt]),
 *  - the `moz-extension://` popup page, loaded into an EngineSession and hosted by the popup UI,
 *  - tab open / close requests from extensions, adopted into the BrowserStore,
 *  - the user-intent gate that stops websites from waking an extension into popping up its pages.
 */
class VelunaraWebExtensionDelegate(private val context: Context) : WebExtensionDelegate {

    companion object {
        private const val TAG = "VelunaraWebExtDelegate"
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun findMainActivity(): MainActivity? {
        var ctx: Context? = context
        while (ctx is android.content.ContextWrapper) {
            if (ctx is MainActivity) return ctx
            ctx = ctx.baseContext
        }
        return com.velunara.browser.engine.gecko.VelunaraGeckoRuntime.getForegroundActivity() as? MainActivity
    }

    private fun nameOf(extension: WebExtension): String? =
        try { extension.getMetadata()?.name } catch (_: Throwable) { null }

    // Lifecycle

    override fun onInstalled(extension: WebExtension) {
        Log.i(TAG, "Extension installed: ${extension.id}")
        VelunaraExtensionManager.onExtensionInstalled(extension.id, nameOf(extension))
    }

    override fun onUninstalled(extension: WebExtension) {
        Log.i(TAG, "Extension uninstalled: ${extension.id}")
        VelunaraExtensionManager.onExtensionUninstalled(extension.id, nameOf(extension))
    }

    override fun onEnabled(extension: WebExtension) {
        Log.i(TAG, "Extension enabled: ${extension.id}")
        VelunaraExtensionManager.refresh()
    }

    override fun onDisabled(extension: WebExtension) {
        Log.i(TAG, "Extension disabled: ${extension.id}")
        VelunaraExtensionManager.refresh()
    }

    override fun onExtensionListUpdated() {
        VelunaraExtensionManager.refresh()
    }

    // Tabs

    // Adopts [engineSession] as a new store tab and returns its id. Body of `WebExtensionSupport`'s `onNewTabOverride`.
    fun openExtensionTab(
        extension: WebExtension?,
        engineSession: EngineSession,
        url: String,
        active: Boolean,
        isPrivate: Boolean
    ): String {
        // An extension may not open its own pages in front of an ordinary website without a user
        // gesture or a fresh install.
        if (url.startsWith("moz-extension://") && extension != null &&
            !VelunaraExtensionManager.isUserInitiatedOpen(extension.id)
        ) {
            Log.i(TAG, "Suppressed non-user tab open (${url.take(60)}) from ${extension.id}")
            try { engineSession.close() } catch (_: Throwable) {}
            return ""
        }
        val tabId = "tab_" + System.currentTimeMillis() + "_" + Math.abs(java.util.UUID.randomUUID().hashCode())
        VelunaraEngineStore.adoptPreparedSession(
            context = context,
            tabId = tabId,
            url = url.ifBlank { "about:blank" },
            title = extension?.let { nameOf(it) } ?: "",
            isIncognito = isPrivate,
            session = engineSession,
            select = active
        )
        if (active) selectInUi(tabId)
        return tabId
    }

    // Selects [tabId] in the store and tells the activity's view model so the visible tab follows.
    fun selectInUi(tabId: String) {
        VelunaraEngineStore.selectTab(context, tabId)
        findMainActivity()?.let { act -> act.runOnUiThread { act.viewModel.selectTab(tabId) } }
    }

    // Closes the store tab with [tabId] (`browser.tabs.remove` on an existing tab).
    fun closeTabById(tabId: String) {
        mainHandler.post {
            try {
                VelunaraEngineStore.removeTab(context, tabId)
                com.velunara.browser.compose.incognito.VelunaraIncognitoSessionManager.syncIncognitoState(context)
            } catch (t: Throwable) {
                Log.w(TAG, "Extension tab close request failed", t)
            }
        }
    }

    // Permission prompts (Velunara Compose dialogs)

    override fun onInstallPermissionRequest(
        extension: WebExtension,
        permissions: List<String>,
        origins: List<String>,
        dataCollectionPermissions: List<String>,
        onPermissionsGranted: (PermissionPromptResponse) -> Unit
    ) {
        val name = nameOf(extension)
        // Curated one-tap installs may skip the ordinary permission dialog only when they do not
        // request data-collection permissions. Those permissions always require an explicit user
        // decision, even for an otherwise trusted extension.
        if (dataCollectionPermissions.isEmpty() &&
            VelunaraExtensionManager.shouldAutoConfirm(extension.id, name)
        ) {
            Log.i(TAG, "Auto-granting permissions for 1-tap/curated extension install ${extension.id}")
            onPermissionsGranted(PermissionPromptResponse(true, true, true))
            return
        }
        VelunaraExtensionManager.showPrompt(
            extensionId = extension.id,
            name = name,
            permissions = permissions + dataCollectionPermissions,
            origins = origins,
            isUpdate = false
        ) { granted -> onPermissionsGranted(PermissionPromptResponse(granted, granted, granted)) }
    }

    override fun onUpdatePermissionRequest(
        extension: WebExtension,
        newPermissions: List<String>,
        newOrigins: List<String>,
        newDataCollectionPermissions: List<String>,
        onPermissionsGranted: (Boolean) -> Unit
    ) {
        VelunaraExtensionManager.showPrompt(
            extensionId = extension.id,
            name = nameOf(extension),
            permissions = newPermissions + newDataCollectionPermissions,
            origins = newOrigins,
            isUpdate = true,
            respond = onPermissionsGranted
        )
    }

    // Actions and popups

    override fun onBrowserActionDefined(extension: WebExtension, action: Action) {
        // BrowserState.extensions already holds the action; VelunaraExtensionManager publishes it per tab.
        Log.d(TAG, "Browser action defined for ${extension.id}")
    }

    override fun onPageActionDefined(extension: WebExtension, action: Action) {
        Log.d(TAG, "Page action defined for ${extension.id}")
    }

    /**
     * The toolbar button was pressed (or the extension called `action.openPopup`). The returned
     * session is the one Gecko loads the extension's own `moz-extension://` popup page into.
     */
    override fun onToggleActionPopup(
        extension: WebExtension,
        engineSession: EngineSession,
        action: Action,
        isPrivate: Boolean
    ): EngineSession? {
        val allowedInPrivate = try { extension.isAllowedInPrivateBrowsing() } catch (_: Throwable) { false }
        if (isPrivate && !allowedInPrivate) {
            Log.i(TAG, "Blocked extension popup in private browsing: ${extension.id}")
            return null
        }
        return VelunaraExtensionManager.createPopupEngineSession(extension.id, nameOf(extension), allowedInPrivate)
    }

    // `runtime.openOptionsPage()`: opens the settings page in a browser tab, gated on user intent.
    override fun onOpenOptionsPage(extension: WebExtension) {
        if (!VelunaraExtensionManager.isUserInitiatedOpen(extension.id)) {
            Log.i(TAG, "Suppressed non-user runtime.openOptionsPage() from ${extension.id}")
            return
        }
        mainHandler.post {
            try { VelunaraExtensionManager.openOptionsPage(extension.id, context) }
            catch (t: Throwable) { Log.w(TAG, "openOptionsPage failed for ${extension.id}", t) }
        }
    }
}
