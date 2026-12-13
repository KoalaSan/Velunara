package com.velunara.browser.tiles

import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import com.velunara.browser.R
import com.velunara.browser.widget.VelunaraSearchWidgetProvider
import com.velunara.browser.widget.VelunaraWidgetIntentRouter

class VelunaraVoiceSearchTileService : VelunaraTileBase() {

    override fun refreshTileState() {
        updateTileState(
            state = Tile.STATE_INACTIVE,
            label = getString(R.string.quick_tile_voice_search_label),
            subtitle = getString(R.string.quick_tile_voice_search_subtitle),
            icon = Icon.createWithResource(this, R.drawable.ic_tile_voice)
        )
    }

    override fun onClick() {
        super.onClick()
        launchIntent(VelunaraWidgetIntentRouter.intentForAction(this, VelunaraSearchWidgetProvider.ACTION_OPEN_VOICE))
    }
}
