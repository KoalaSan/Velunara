package com.velunara.browser.tiles

import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.widget.VelunaraSearchWidgetProvider

class VelunaraBookmarksTileService : VelunaraTileBase() {

    override fun refreshTileState() {
        updateTileState(
            state = Tile.STATE_INACTIVE,
            label = getString(R.string.quick_tile_bookmarks_label),
            subtitle = getString(R.string.quick_tile_bookmarks_subtitle),
            icon = Icon.createWithResource(this, R.drawable.ic_tile_bookmarks)
        )
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = VelunaraSearchWidgetProvider.ACTION_OPEN_BOOKMARKS
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        launchIntent(intent)
    }
}
