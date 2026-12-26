package com.velunara.browser.tiles

import android.content.Context
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import androidx.preference.PreferenceManager
import com.velunara.browser.R
import com.velunara.browser.browser.VelunaraAdBlockEngine
import com.velunara.browser.browser.VelunaraAdBlockMode

// Quick Settings Toggle Tile for Velunara Ad & Tracker Blocker. Cycles through: Off -> Standard -> Aggressive -> Off.
class VelunaraAdBlockTileService : VelunaraTileBase() {

    override val observedPrefKeys: Set<String> = setOf("sp_ad_block", "sp_adblock_protection_mode")

    override fun refreshTileState() {
        val mode = VelunaraAdBlockEngine.getAdBlockMode(this)
        val isActive = mode != VelunaraAdBlockMode.DISABLED
        val subtitle = when (mode) {
            VelunaraAdBlockMode.DISABLED -> getString(R.string.quick_tile_adblock_off)
            VelunaraAdBlockMode.STANDARD -> getString(R.string.quick_tile_adblock_standard)
            VelunaraAdBlockMode.AGGRESSIVE -> getString(R.string.quick_tile_adblock_aggressive)
        }
        updateTileState(
            state = if (isActive) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE,
            label = getString(R.string.quick_tile_adblock_label),
            subtitle = subtitle,
            icon = Icon.createWithResource(this, R.drawable.ic_tile_adblock)
        )
    }

    override fun onClick() {
        super.onClick()
        val currentMode = VelunaraAdBlockEngine.getAdBlockMode(this)
        val next = cycleNextMode(currentMode)
        VelunaraAdBlockEngine.setAdBlockMode(this, next)
        refreshTileState()
    }

    companion object {
        fun cycleNextMode(current: VelunaraAdBlockMode): VelunaraAdBlockMode = when (current) {
            VelunaraAdBlockMode.DISABLED -> VelunaraAdBlockMode.STANDARD
            VelunaraAdBlockMode.STANDARD -> VelunaraAdBlockMode.AGGRESSIVE
            VelunaraAdBlockMode.AGGRESSIVE -> VelunaraAdBlockMode.DISABLED
        }
    }
}
