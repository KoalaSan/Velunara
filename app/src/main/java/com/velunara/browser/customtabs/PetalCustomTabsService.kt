package com.velunara.browser.customtabs

import mozilla.components.concept.engine.Engine
import mozilla.components.feature.customtabs.AbstractCustomTabsService
import mozilla.components.feature.customtabs.store.CustomTabsServiceStore
import com.velunara.browser.engine.gecko.VelunaraEngineStore

/**
 * VelunaraCustomTabsService
 * Bound service extending Mozilla Android Components [AbstractCustomTabsService].
 * Enables external third-party apps to discover Velunara as an official Custom Tabs provider,
 * establish warm sessions, and speculatively warm up GeckoView.
 */
class VelunaraCustomTabsService : AbstractCustomTabsService() {
    override val engine: Engine by lazy {
        VelunaraEngineStore.getEngine(applicationContext)
    }

    override val customTabsServiceStore: CustomTabsServiceStore by lazy {
        VelunaraEngineStore.getCustomTabsServiceStore()
    }
}
