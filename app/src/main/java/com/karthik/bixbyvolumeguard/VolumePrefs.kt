package com.karthik.bixbyvolumeguard

import android.content.Context
import android.content.SharedPreferences

object VolumePrefs {
    private const val PREFS_NAME = "bixby_volume_guard_prefs"

    private const val KEY_BLOCK_PHYSICAL_KEYS = "block_physical_keys"
    private const val KEY_SPIKE_GUARD = "spike_guard"
    private const val KEY_STRICT_LOCK = "strict_lock"
    private const val KEY_MAX_MEDIA_PCT = "max_media_pct"
    private const val KEY_MAX_RING_PCT = "max_ring_pct"
    private const val KEY_BIXBY_ACTION = "bixby_action"
    private const val KEY_BIXBY_DIRECT_MODE = "bixby_direct_mode"
    private const val KEY_USER_ADJUST_UNTIL = "user_adjust_until"
    private const val KEY_BLOCKED_KEYS_COUNT = "blocked_keys_count"
    private const val KEY_BLOCKED_SPIKES_COUNT = "blocked_spikes_count"
    private const val KEY_LOCKED_MEDIA_VOL = "locked_media_vol"
    private const val KEY_LOCKED_RING_VOL = "locked_ring_vol"
    private const val KEY_LOCKED_NOTIF_VOL = "locked_notif_vol"
    private const val KEY_LOCKED_ALARM_VOL = "locked_alarm_vol"

    const val ACTION_SOUND_BAR = "SOUND_BAR"
    const val ACTION_MUTE_TOGGLE = "MUTE_TOGGLE"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isBlockPhysicalKeys(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BLOCK_PHYSICAL_KEYS, true)

    fun setBlockPhysicalKeys(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BLOCK_PHYSICAL_KEYS, enabled).apply()
    }

    fun isSpikeGuardEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SPIKE_GUARD, true)

    fun setSpikeGuardEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SPIKE_GUARD, enabled).apply()
    }

    fun isStrictLockMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_STRICT_LOCK, false)

    fun setStrictLockMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_STRICT_LOCK, enabled).apply()
    }

    fun getMaxMediaPercent(context: Context): Int =
        prefs(context).getInt(KEY_MAX_MEDIA_PCT, 75)

    fun setMaxMediaPercent(context: Context, percent: Int) {
        prefs(context).edit().putInt(KEY_MAX_MEDIA_PCT, percent.coerceIn(10, 100)).apply()
    }

    fun getMaxRingPercent(context: Context): Int =
        prefs(context).getInt(KEY_MAX_RING_PCT, 75)

    fun setMaxRingPercent(context: Context, percent: Int) {
        prefs(context).edit().putInt(KEY_MAX_RING_PCT, percent.coerceIn(10, 100)).apply()
    }

    fun getBixbyAction(context: Context): String =
        prefs(context).getString(KEY_BIXBY_ACTION, ACTION_SOUND_BAR) ?: ACTION_SOUND_BAR

    fun setBixbyAction(context: Context, action: String) {
        prefs(context).edit().putString(KEY_BIXBY_ACTION, action).apply()
    }

    fun isBixbyDirectMode(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BIXBY_DIRECT_MODE, false)

    fun setBixbyDirectMode(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_BIXBY_DIRECT_MODE, enabled).apply()
    }

    fun grantUserAdjustWindow(context: Context, durationMs: Long = 15_000L) {
        val until = System.currentTimeMillis() + durationMs
        prefs(context).edit().putLong(KEY_USER_ADJUST_UNTIL, until).apply()
    }

    fun isInUserAdjustWindow(context: Context): Boolean =
        System.currentTimeMillis() <= prefs(context).getLong(KEY_USER_ADJUST_UNTIL, 0L)

    fun getBlockedKeysCount(context: Context): Int =
        prefs(context).getInt(KEY_BLOCKED_KEYS_COUNT, 0)

    fun incrementBlockedKeysCount(context: Context) {
        val next = getBlockedKeysCount(context) + 1
        prefs(context).edit().putInt(KEY_BLOCKED_KEYS_COUNT, next).apply()
    }

    fun getBlockedSpikesCount(context: Context): Int =
        prefs(context).getInt(KEY_BLOCKED_SPIKES_COUNT, 0)

    fun incrementBlockedSpikesCount(context: Context) {
        val next = getBlockedSpikesCount(context) + 1
        prefs(context).edit().putInt(KEY_BLOCKED_SPIKES_COUNT, next).apply()
    }

    fun resetCounters(context: Context) {
        prefs(context).edit()
            .putInt(KEY_BLOCKED_KEYS_COUNT, 0)
            .putInt(KEY_BLOCKED_SPIKES_COUNT, 0)
            .apply()
    }

    fun saveLockedVolume(context: Context, streamType: Int, level: Int) {
        val key = streamKey(streamType) ?: return
        prefs(context).edit().putInt(key, level).apply()
    }

    fun getLockedVolume(context: Context, streamType: Int): Int {
        val key = streamKey(streamType) ?: return -1
        return prefs(context).getInt(key, -1)
    }

    private fun streamKey(streamType: Int): String? = when (streamType) {
        android.media.AudioManager.STREAM_MUSIC -> KEY_LOCKED_MEDIA_VOL
        android.media.AudioManager.STREAM_RING -> KEY_LOCKED_RING_VOL
        android.media.AudioManager.STREAM_NOTIFICATION -> KEY_LOCKED_NOTIF_VOL
        android.media.AudioManager.STREAM_ALARM -> KEY_LOCKED_ALARM_VOL
        else -> null
    }
}
