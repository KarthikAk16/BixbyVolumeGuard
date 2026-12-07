package com.karthik.bixbyvolumeguard

import android.app.Activity
import android.os.Bundle

class BixbyTriggerActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        when (VolumePrefs.getBixbyAction(this)) {
            VolumePrefs.ACTION_MUTE_TOGGLE -> VolumeController.toggleMediaMute(this)
            else -> VolumeController.showSystemSoundBar(this)
        }

        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
