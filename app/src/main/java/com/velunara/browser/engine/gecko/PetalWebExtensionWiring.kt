package com.velunara.browser.engine.gecko

import android.content.Context
import android.util.Log
import com.velunara.browser.extensions.VelunaraExtensionManager
import com.velunara.browser.extensions.VelunaraWebExtensionDelegate
import mozilla.components.browser.engine.gecko.GeckoEngine
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.concept.engine.EngineSession
import mozilla.components.concept.engine.webextension.Action
import mozilla.components.concept.engine.webextension.PermissionPromptResponse
import mozilla.components.concept.engine.webextension.WebExtension
import mozilla.components.concept.engine.webextension.WebExtensionDelegate
import mozilla.components.concept.engine.webextension.WebExtensionRuntime
import mozilla.components.support.webextensions.WebExtensionSupport

/**
 * Wires Mozilla's [WebExtensionSupport] together with [VelunaraWebExtensionDelegate].
 *
 * Gecko accepts exactly one [WebExtensionDelegate] per runtime, and `WebExtensionSupport` registers
 * its own through `runtime.registerWebExtensionDelegate`. Registering Velunara's delegate directly would
 * replace it and stop `BrowserState.extensions` / `TabSessionState.extensionState` from updating, so
 * `WebExtensionSupport` is handed a thin runtime wrapper whose `registerWebExtensionDelegate` installs
 * a composite: lifecycle and action events reach both delegates (Support first), while prompts, popups,
 * tab and options-page requests are answered by Velunara alone.
 */
internal object VelunaraWebExtensionWiring {
    private const val TAG = "VelunaraWebExtWiring"

    fun initialize(context: Context, engine: GeckoEngine, store: BrowserStore) {
        val delegate = VelunaraWebExtensionDelegate(context)
        WebExtensionSupport.initialize(
            runtime = VelunaraWebExtensionRuntime(engine, delegate),
            store = store,
            // Extension-created tabs, and tabs an extension closes or selects through the tabs API.
            onNewTabOverride = { extension, engineSession, url, active, isPrivate ->
                delegate.openExtensionTab(extension, engineSession, url, active, isPrivate)
            },
            onCloseTabOverride = { _, tabId -> delegate.closeTabById(tabId) },
            onSelectTabOverride = { _, tabId -> delegate.selectInUi(tabId) },
            onUpdatePermissionRequest = { extension, newPermissions, newOrigins, newDataCollectionPermissions, onPermissionsGranted ->
                delegate.onUpdatePermissionRequest(
                    extension, newPermissions, newOrigins, newDataCollectionPermissions, onPermissionsGranted
                )
            },
            onExtensionsLoaded = { extensions ->
                Log.i(TAG, "Extensions loaded: ${extensions.size}")
                VelunaraExtensionManager.refresh()
            }
        )
        Log.i(TAG, "Initialized WebExtensionSupport with VelunaraWebExtensionDelegate")
    }

    private class VelunaraWebExtensionRuntime(
        private val engine: GeckoEngine,
        private val velunara: VelunaraWebExtensionDelegate
    ) : WebExtensionRuntime by engine {
        override fun registerWebExtensionDelegate(webExtensionDelegate: WebExtensionDelegate) {
            engine.registerWebExtensionDelegate(VelunaraCompositeDelegate(webExtensionDelegate, velunara))
        }
    }

    private class VelunaraCompositeDelegate(
        private val support: WebExtensionDelegate,
        private val velunara: VelunaraWebExtensionDelegate
    ) : WebExtensionDelegate by support {

        // Lifecycle: Support records the extension in the store first, then Velunara refreshes its UI state.
        override fun onInstalled(extension: WebExtension) { support.onInstalled(extension); velunara.onInstalled(extension) }
        override fun onUninstalled(extension: WebExtension) { support.onUninstalled(extension); velunara.onUninstalled(extension) }
        override fun onEnabled(extension: WebExtension) { support.onEnabled(extension); velunara.onEnabled(extension) }
        override fun onDisabled(extension: WebExtension) { support.onDisabled(extension); velunara.onDisabled(extension) }
        override fun onExtensionListUpdated() { support.onExtensionListUpdated(); velunara.onExtensionListUpdated() }
        override fun onBrowserActionDefined(extension: WebExtension, action: Action) {
            support.onBrowserActionDefined(extension, action); velunara.onBrowserActionDefined(extension, action)
        }
        override fun onPageActionDefined(extension: WebExtension, action: Action) {
            support.onPageActionDefined(extension, action); velunara.onPageActionDefined(extension, action)
        }

        // Velunara-only prompts, popups, and options pages (tabs flow through WebExtensionSupport overrides).
        override fun onInstallPermissionRequest(
            extension: WebExtension,
            permissions: List<String>,
            origins: List<String>,
            dataCollectionPermissions: List<String>,
            onConfirm: (PermissionPromptResponse) -> Unit
        ) = velunara.onInstallPermissionRequest(extension, permissions, origins, dataCollectionPermissions, onConfirm)

        override fun onUpdatePermissionRequest(
            extension: WebExtension,
            newPermissions: List<String>,
            newOrigins: List<String>,
            newDataCollectionPermissions: List<String>,
            onPermissionsGranted: (Boolean) -> Unit
        ) = velunara.onUpdatePermissionRequest(
            extension, newPermissions, newOrigins, newDataCollectionPermissions, onPermissionsGranted
        )

        override fun onToggleActionPopup(
            extension: WebExtension,
            engineSession: EngineSession,
            action: Action,
            isPrivate: Boolean
        ): EngineSession? =
            velunara.onToggleActionPopup(extension, engineSession, action, isPrivate)

        override fun onOpenOptionsPage(extension: WebExtension) =
            velunara.onOpenOptionsPage(extension)
    }
}
