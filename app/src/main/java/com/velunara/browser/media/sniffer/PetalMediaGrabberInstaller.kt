package com.velunara.browser.media.sniffer

import android.content.Context
import com.velunara.browser.extensions.VelunaraBuiltInExtensionManager

/**
 * Installs the passive network-level sniffer early (called from Application start-up).
 *
 * The extension and its native-message bridge are owned by [VelunaraBuiltInExtensionManager].
 * This installer used to ship its own copy that force-enabled the extension on every launch,
 * racing the manager (which applies the user's on/off toggle) and replacing its message
 * delegate with a narrower one that ignored REQUEST_DOWNLOAD / GET_NATIVE_PLAYER_STATE.
 */
object VelunaraMediaGrabberInstaller {
    private const val ID = "velunara-media-grabber@velunarabrowser.app"

    fun install(context: Context) {
        VelunaraBuiltInExtensionManager.ensureInstalled(context, ID)
    }
}
