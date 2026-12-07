package com.karthik.bixbyvolumeguard

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class SoundBarTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_ACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        VolumeController.showSystemSoundBar(this)
    }
}
