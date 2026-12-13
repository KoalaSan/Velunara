package com.velunara.browser.tiles

import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import com.velunara.browser.R
import com.velunara.browser.activity.MainActivity
import com.velunara.browser.widget.VelunaraSearchWidgetProvider

class VelunaraSnapCameraTileService : VelunaraTileBase() {

    override fun refreshTileState() {
        updateTileState(
            state = Tile.STATE_INACTIVE,
            label = getString(R.string.quick_tile_snap_camera_label),
            subtitle = getString(R.string.quick_tile_snap_camera_subtitle),
            icon = Icon.createWithResource(this, R.drawable.ic_tile_camera)
        )
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, com.velunara.browser.lens.VelunaraScannerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        launchIntent(intent)
    }
}
