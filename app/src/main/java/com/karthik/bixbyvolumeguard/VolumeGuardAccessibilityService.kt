package com.karthik.bixbyvolumeguard

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class VolumeGuardAccessibilityService : AccessibilityService() {

    companion object {
        private const val SAMSUNG_BIXBY_KEYCODE = 1082
        private const val SAMSUNG_BIXBY_SCANCODE = 703

        @Volatile
        var isRunning: Boolean = false
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isRunning = true
        VolumeController.snapshotCurrentVolumes(this)
        if (VolumePrefs.isSpikeGuardEnabled(this)) {
            VolumeGuardForegroundService.start(this)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No UI event processing needed; key filtering is handled in onKeyEvent.
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode

        // 1. Block broken physical Volume Up / Down / Mute hardware buttons
        if (VolumePrefs.isBlockPhysicalKeys(this) && isVolumeKey(keyCode)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                VolumePrefs.incrementBlockedKeysCount(this)
            }
            return true
        }

        // 2. Fallback: if Bixby key reaches AccessibilityService (e.g., Bixby disabled via ADB)
        if (isBixbyKey(event)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                executeBixbyAction()
            }
            return true
        }

        return super.onKeyEvent(event)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        isRunning = false
        return super.onUnbind(intent)
    }

    private fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE

    private fun isBixbyKey(event: KeyEvent): Boolean =
        event.keyCode == SAMSUNG_BIXBY_KEYCODE ||
            event.scanCode == SAMSUNG_BIXBY_SCANCODE ||
            event.keyCode == KeyEvent.KEYCODE_ASSIST

    private fun executeBixbyAction() {
        when (VolumePrefs.getBixbyAction(this)) {
            VolumePrefs.ACTION_MUTE_TOGGLE -> VolumeController.toggleMediaMute(this)
            else -> VolumeController.showSystemSoundBar(this)
        }
    }
}
