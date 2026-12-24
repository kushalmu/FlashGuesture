package com.kushal.lumen.service

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.kushal.lumen.engine.LumenRuntime

/**
 * Android Quick Settings shade tile for instant one-tap LUMEN torch toggling.
 */
class LumenTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        LumenRuntime.init(applicationContext)
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        LumenRuntime.init(applicationContext)
        LumenRuntime.torch.toggle(fromGesture = false)
        syncTile()
    }

    private fun syncTile() {
        val tile = qsTile ?: return
        val on = LumenRuntime.torchState.value.isOn
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = if (on) "FlashGuesture ON" else "FlashGuesture"
        tile.updateTile()
    }
}
