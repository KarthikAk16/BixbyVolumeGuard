package com.karthik.bixbyvolumeguard

import android.content.Context
import android.media.AudioManager
import kotlin.math.roundToInt

object VolumeController {

    private val guardedStreams = intArrayOf(
        AudioManager.STREAM_MUSIC,
        AudioManager.STREAM_RING,
        AudioManager.STREAM_NOTIFICATION,
        AudioManager.STREAM_ALARM
    )

    @Volatile
    private var lastGuardWriteMs = 0L

    private val lastKnownVolumes = mutableMapOf<Int, Int>()
    private var preMuteMediaVolume: Int = -1

    fun snapshotCurrentVolumes(context: Context) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        for (stream in guardedStreams) {
            val current = am.getStreamVolume(stream)
            lastKnownVolumes[stream] = current
            VolumePrefs.saveLockedVolume(context, stream, current)
        }
    }

    fun showSystemSoundBar(context: Context) {
        VolumePrefs.grantUserAdjustWindow(context, 15_000L)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        // Adjust with ADJUST_SAME + FLAG_SHOW_UI opens the native Samsung Note 9 Sound Bar
        am.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_SAME,
            AudioManager.FLAG_SHOW_UI
        )
    }

    fun toggleMediaMute(context: Context) {
        VolumePrefs.grantUserAdjustWindow(context, 5_000L)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (current > 0) {
            preMuteMediaVolume = current
            setStreamVolumeSafe(context, am, AudioManager.STREAM_MUSIC, 0, showUi = true)
        } else {
            val restore = if (preMuteMediaVolume > 0) preMuteMediaVolume else (am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) / 3).coerceAtLeast(1)
            setStreamVolumeSafe(context, am, AudioManager.STREAM_MUSIC, restore, showUi = true)
        }
    }

    fun setStreamVolumeFromApp(context: Context, streamType: Int, targetLevel: Int, showUi: Boolean = false) {
        VolumePrefs.grantUserAdjustWindow(context, 10_000L)
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        setStreamVolumeSafe(context, am, streamType, targetLevel, showUi)
        VolumePrefs.saveLockedVolume(context, streamType, targetLevel)
        lastKnownVolumes[streamType] = targetLevel
    }

    fun onVolumeChanged(context: Context, streamType: Int, newVolume: Int) {
        if (!VolumePrefs.isSpikeGuardEnabled(context)) {
            lastKnownVolumes[streamType] = newVolume
            return
        }

        // Ignore broadcasts triggered by our own guard rollback
        val now = System.currentTimeMillis()
        if (now - lastGuardWriteMs < 250L) {
            return
        }

        if (streamType !in guardedStreams) return

        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxSystem = am.getStreamMaxVolume(streamType)
        val inUserWindow = VolumePrefs.isInUserAdjustWindow(context)

        // 1. Strict Lock Mode: revert any external volume change outside the user's Bixby/app window
        if (VolumePrefs.isStrictLockMode(context)) {
            val locked = VolumePrefs.getLockedVolume(context, streamType)
            if (inUserWindow) {
                // User is intentionally adjusting via Sound Bar or app; update locked level
                VolumePrefs.saveLockedVolume(context, streamType, newVolume)
                lastKnownVolumes[streamType] = newVolume
            } else if (locked in 0..maxSystem && newVolume != locked) {
                setStreamVolumeSafe(context, am, streamType, locked, showUi = false)
                VolumePrefs.incrementBlockedSpikesCount(context)
                return
            }
        }

        // 2. Max Safe Volume Cap: always enforce even if screen is off or in user window
        val maxCapPercent = when (streamType) {
            AudioManager.STREAM_MUSIC -> VolumePrefs.getMaxMediaPercent(context)
            AudioManager.STREAM_RING, AudioManager.STREAM_NOTIFICATION -> VolumePrefs.getMaxRingPercent(context)
            else -> 100
        }
        val maxAllowed = ((maxSystem * maxCapPercent) / 100.0).roundToInt().coerceIn(1, maxSystem)

        if (newVolume > maxAllowed) {
            setStreamVolumeSafe(context, am, streamType, maxAllowed, showUi = false)
            lastKnownVolumes[streamType] = maxAllowed
            VolumePrefs.saveLockedVolume(context, streamType, maxAllowed)
            VolumePrefs.incrementBlockedSpikesCount(context)
            return
        }

        // 3. Sudden Spike Detection (when not in user adjust window and not strict lock):
        // If volume jumps by >= 2 steps at once without user opening Sound Bar, roll it back.
        val previous = lastKnownVolumes[streamType]
        if (!inUserWindow && previous != null && kotlin.math.abs(newVolume - previous) >= 2) {
            setStreamVolumeSafe(context, am, streamType, previous, showUi = false)
            VolumePrefs.incrementBlockedSpikesCount(context)
            return
        }

        lastKnownVolumes[streamType] = newVolume
        if (inUserWindow) {
            VolumePrefs.saveLockedVolume(context, streamType, newVolume)
        }
    }

    private fun setStreamVolumeSafe(
        context: Context,
        am: AudioManager,
        streamType: Int,
        targetLevel: Int,
        showUi: Boolean
    ) {
        val max = am.getStreamMaxVolume(streamType)
        val clamped = targetLevel.coerceIn(0, max)
        lastGuardWriteMs = System.currentTimeMillis()
        val flags = if (showUi) AudioManager.FLAG_SHOW_UI else 0
        try {
            am.setStreamVolume(streamType, clamped, flags)
            lastKnownVolumes[streamType] = clamped
        } catch (_: SecurityException) {
            // Do Not Disturb policy may restrict ring/notification changes on some devices
        }
    }
}
