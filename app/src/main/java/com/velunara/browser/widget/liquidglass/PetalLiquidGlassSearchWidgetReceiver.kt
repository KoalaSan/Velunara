package com.velunara.browser.widget.liquidglass

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle

// Velunara Search (Liquid Glass) widget provider. Logic lives in [VelunaraLiquidGlassWidgetBinder].
class VelunaraLiquidGlassSearchWidgetReceiver : android.appwidget.AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        VelunaraWallpaperBlurHelper.rebakeAllFromWallpaper(context.applicationContext)
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        for (id in appWidgetIds) VelunaraLiquidGlassWidgetBinder.update(context, appWidgetManager, id, false)
    }

    // Resized: the old baked bitmap no longer fits, so the service retakes the capture.
    override fun onAppWidgetOptionsChanged(
        context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        VelunaraLiquidGlassWidgetBinder.update(context, appWidgetManager, appWidgetId, false)
        VelunaraGlassAccessibilityService.onCapturesInvalidated()
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) VelunaraWallpaperBlurHelper.removeWidgetRect(context, id)
    }

    companion object {
        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) =
            VelunaraLiquidGlassWidgetBinder.update(context, appWidgetManager, appWidgetId, false)
    }
}
