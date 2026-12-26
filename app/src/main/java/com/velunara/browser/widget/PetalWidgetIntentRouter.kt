package com.velunara.browser.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.activity.VelunaraQuickSearchActivity
import com.velunara.browser.lens.VelunaraScannerActivity

/**
 * Single router mapping widget and tile actions to the right Activity (Brave/Chrome style).
 *
 * - Search, Voice, and widget Incognito search open [VelunaraQuickSearchActivity] directly so
 *   the full browser task isn't brought forward until the user actually submits a search/URL.
 * - Lens/QR opens [VelunaraScannerActivity] directly without bouncing through [MainActivity].
 * - In-browser tabs/destinations (New Tab, Bookmarks, Downloads, AI Search) route to [MainActivity].
 */
object VelunaraWidgetIntentRouter {

    fun intentForAction(context: Context, action: String?): Intent {
        return when (action) {
            VelunaraSearchWidgetProvider.ACTION_OPEN_SEARCH, null -> {
                Intent(context, VelunaraQuickSearchActivity::class.java).apply {
                    this.action = VelunaraSearchWidgetProvider.ACTION_OPEN_SEARCH
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            VelunaraSearchWidgetProvider.ACTION_OPEN_VOICE -> {
                Intent(context, VelunaraQuickSearchActivity::class.java).apply {
                    this.action = VelunaraSearchWidgetProvider.ACTION_OPEN_VOICE
                    putExtra(VelunaraQuickSearchActivity.EXTRA_START_VOICE, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO -> {
                Intent(context, VelunaraQuickSearchActivity::class.java).apply {
                    this.action = VelunaraSearchWidgetProvider.ACTION_OPEN_INCOGNITO
                    putExtra(VelunaraQuickSearchActivity.EXTRA_INCOGNITO, true)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            VelunaraSearchWidgetProvider.ACTION_OPEN_LENS,
            VelunaraSearchWidgetProvider.ACTION_OPEN_SNAP_CAMERA -> {
                Intent(context, VelunaraScannerActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
            }

            else -> {
                Intent(context, MainActivity::class.java).apply {
                    this.action = action
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
            }
        }
    }

    fun pendingIntentForAction(context: Context, action: String?): PendingIntent {
        val intent = intentForAction(context, action)
        val requestCode = (action ?: VelunaraSearchWidgetProvider.ACTION_OPEN_SEARCH).hashCode()
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
