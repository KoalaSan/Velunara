package com.velunara.browser.widget

import android.content.Context
import com.velunara.browser.widget.glance.VelunaraSearchGlanceWidgetUpdater
import com.velunara.browser.widget.glance.VelunaraWidgetShapes
import com.velunara.browser.widget.liquidglass.VelunaraLiquidGlassWidgetBinder

// Action constants for Velunara's home screen search widget.
object VelunaraSearchWidgetProvider {

    const val ACTION_OPEN_SEARCH = "com.velunara.browser.action.OPEN_SEARCH"
    const val ACTION_OPEN_VOICE = "com.velunara.browser.action.OPEN_VOICE"
    const val ACTION_OPEN_AI_SEARCH = "com.velunara.browser.action.OPEN_AI_SEARCH"
    const val ACTION_OPEN_INCOGNITO = "com.velunara.browser.action.OPEN_INCOGNITO"
    const val ACTION_OPEN_BOOKMARKS = "com.velunara.browser.action.OPEN_BOOKMARKS"
    const val ACTION_OPEN_DOWNLOADS = "com.velunara.browser.action.OPEN_DOWNLOADS"
    const val ACTION_OPEN_NEW_TAB = "com.velunara.browser.action.OPEN_NEW_TAB"
    const val ACTION_OPEN_LENS = "com.velunara.browser.action.OPEN_LENS"
    const val ACTION_OPEN_SNAP_CAMERA = "com.velunara.browser.action.OPEN_SNAP_CAMERA"
    const val ACTION_OPEN_MENU = "com.velunara.browser.action.OPEN_MENU"
    const val ACTION_OPEN_TABS = "com.velunara.browser.action.OPEN_TABS"
    const val ACTION_OPEN_HISTORY = "com.velunara.browser.action.OPEN_HISTORY"

    // Refreshes every placed Glance and Liquid Glass widget, e.g. after theme, font, or night-mode changes.
    @JvmStatic
    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        VelunaraWidgetShapes.clear()
        VelunaraSearchGlanceWidgetUpdater.refresh(appContext)
        try {
            VelunaraLiquidGlassWidgetBinder.updateAll(appContext)
        } catch (_: Throwable) {}
    }
}
