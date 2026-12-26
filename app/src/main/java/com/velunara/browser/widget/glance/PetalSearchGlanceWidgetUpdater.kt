package com.velunara.browser.widget.glance

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * `GlanceAppWidget.updateAll()` is a suspend function, so this gives existing Java
 * call sites (theme/palette pickers in Settings) a static entry point to refresh every placed
 * instance of Velunara Glance widgets (Quick Search, Shortcuts & Bookmarks, and Mode Switcher).
 */
object VelunaraSearchGlanceWidgetUpdater {

    @JvmStatic
    fun refresh(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                VelunaraSearchVelunara1Widget().updateAll(appContext)
                VelunaraSearchVelunara2Widget().updateAll(appContext)
                VelunaraSearchVelunara3Widget().updateAll(appContext)
            } catch (e: Exception) {
                android.util.Log.e("VelunaraWidgetUpdater", "Error updating Glance search widgets", e)
            }
        }
    }
}
