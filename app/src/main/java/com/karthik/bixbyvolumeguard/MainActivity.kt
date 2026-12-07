package com.karthik.bixbyvolumeguard

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.karthik.bixbyvolumeguard.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_OPEN_SETTINGS = "open_settings"
    }

    private lateinit var binding: ActivityMainBinding
    private lateinit var audioManager: AudioManager
    private var uiInitialized = false

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            if (VolumePrefs.isSpikeGuardEnabled(this)) {
                VolumeGuardForegroundService.start(this)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val openSettings = intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true
        if (!openSettings && VolumePrefs.isBixbyDirectMode(this)) {
            super.onCreate(savedInstanceState)
            triggerBixbyAction()
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
            return
        }

        setTheme(R.style.Theme_BixbyVolumeGuard)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        uiInitialized = true

        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager

        requestNotificationPermissionIfNeeded()
        setupControls()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val openSettings = intent.getBooleanExtra(EXTRA_OPEN_SETTINGS, false)
        if (!openSettings && VolumePrefs.isBixbyDirectMode(this)) {
            triggerBixbyAction()
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    override fun onResume() {
        super.onResume()
        if (uiInitialized) {
            refreshUiState()
        }
    }

    private fun triggerBixbyAction() {
        binding.switchBixbyDirectMode.isChecked = VolumePrefs.isBixbyDirectMode(this)

        when (VolumePrefs.getBixbyAction(this)) {
            VolumePrefs.ACTION_MUTE_TOGGLE -> VolumeController.toggleMediaMute(this)
            else -> VolumeController.showSystemSoundBar(this)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (VolumePrefs.isSpikeGuardEnabled(this)) {
            VolumeGuardForegroundService.start(this)
        }
    }

    private fun setupControls() {
        binding.btnEnableAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.btnTestSoundBar.setOnClickListener {
            VolumeController.showSystemSoundBar(this)
        }

        setupVolumeSlider(
            seekBar = binding.seekMediaVolume,
            streamType = AudioManager.STREAM_MUSIC
        ) { level, max ->
            binding.tvMediaLabel.text = "Media Volume ($level / $max)"
        }

        setupVolumeSlider(
            seekBar = binding.seekRingVolume,
            streamType = AudioManager.STREAM_RING
        ) { level, max ->
            binding.tvRingLabel.text = "Ringtone Volume ($level / $max)"
        }

        binding.switchBlockKeys.setOnCheckedChangeListener { _, isChecked ->
            VolumePrefs.setBlockPhysicalKeys(this, isChecked)
        }

        binding.switchSpikeGuard.setOnCheckedChangeListener { _, isChecked ->
            VolumePrefs.setSpikeGuardEnabled(this, isChecked)
            if (isChecked) {
                VolumeGuardForegroundService.start(this)
            } else {
                VolumeGuardForegroundService.stop(this)
            }
        }

        binding.switchStrictLock.setOnCheckedChangeListener { _, isChecked ->
            VolumePrefs.setStrictLockMode(this, isChecked)
            if (isChecked) {
                VolumeController.snapshotCurrentVolumes(this)
            }
        }

        binding.seekMaxMediaCap.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = progress + 10
                binding.tvMaxMediaCap.text = "Max Safe Media Cap: $pct%"
                if (fromUser) {
                    VolumePrefs.setMaxMediaPercent(this@MainActivity, pct)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.seekMaxRingCap.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = progress + 10
                binding.tvMaxRingCap.text = "Max Safe Ringtone Cap: $pct%"
                if (fromUser) {
                    VolumePrefs.setMaxRingPercent(this@MainActivity, pct)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.switchBixbyDirectMode.setOnCheckedChangeListener { _, isChecked ->
            VolumePrefs.setBixbyDirectMode(this, isChecked)
        }

        binding.radioBixbyAction.setOnCheckedChangeListener { _, checkedId ->
            val action = when (checkedId) {
                R.id.rbMuteToggle -> VolumePrefs.ACTION_MUTE_TOGGLE
                else -> VolumePrefs.ACTION_SOUND_BAR
            }
            VolumePrefs.setBixbyAction(this, action)
        }
    }

    private fun setupVolumeSlider(
        seekBar: SeekBar,
        streamType: Int,
        onLabelUpdate: (Int, Int) -> Unit
    ) {
        val max = audioManager.getStreamMaxVolume(streamType)
        seekBar.max = max
        val current = audioManager.getStreamVolume(streamType)
        seekBar.progress = current
        onLabelUpdate(current, max)

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                onLabelUpdate(progress, max)
                if (fromUser) {
                    VolumeController.setStreamVolumeFromApp(this@MainActivity, streamType, progress)
                }
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
    }

    private fun refreshUiState() {
        val accessibilityActive = isAccessibilityServiceEnabled()
        if (accessibilityActive) {
            binding.tvAccessibilityStatus.text = "Key Blocker: ACTIVE (Volume buttons blocked)"
            binding.tvAccessibilityStatus.setTextColor(getColor(R.color.status_ok))
        } else {
            binding.tvAccessibilityStatus.text = "Key Blocker: NOT ENABLED (Tap Accessibility Settings)"
            binding.tvAccessibilityStatus.setTextColor(getColor(R.color.status_warn))
        }

        val blockedKeys = VolumePrefs.getBlockedKeysCount(this)
        val blockedSpikes = VolumePrefs.getBlockedSpikesCount(this)
        binding.tvCounters.text = "Blocked presses: $blockedKeys  •  Blocked spikes: $blockedSpikes"

        binding.switchBlockKeys.isChecked = VolumePrefs.isBlockPhysicalKeys(this)
        binding.switchSpikeGuard.isChecked = VolumePrefs.isSpikeGuardEnabled(this)
        binding.switchStrictLock.isChecked = VolumePrefs.isStrictLockMode(this)

        val maxMediaPct = VolumePrefs.getMaxMediaPercent(this)
        binding.seekMaxMediaCap.progress = (maxMediaPct - 10).coerceIn(0, 90)
        binding.tvMaxMediaCap.text = "Max Safe Media Cap: $maxMediaPct%"

        val maxRingPct = VolumePrefs.getMaxRingPercent(this)
        binding.seekMaxRingCap.progress = (maxRingPct - 10).coerceIn(0, 90)
        binding.tvMaxRingCap.text = "Max Safe Ringtone Cap: $maxRingPct%"

        val mediaCurrent = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val mediaMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        binding.seekMediaVolume.progress = mediaCurrent
        binding.tvMediaLabel.text = "Media Volume ($mediaCurrent / $mediaMax)"

        val ringCurrent = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        val ringMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
        binding.seekRingVolume.progress = ringCurrent
        binding.tvRingLabel.text = "Ringtone Volume ($ringCurrent / $ringMax)"

        binding.switchBixbyDirectMode.isChecked = VolumePrefs.isBixbyDirectMode(this)

        when (VolumePrefs.getBixbyAction(this)) {
            VolumePrefs.ACTION_MUTE_TOGGLE -> binding.rbMuteToggle.isChecked = true
            else -> binding.rbSoundBar.isChecked = true
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        if (VolumeGuardAccessibilityService.isRunning) return true
        val expectedComponent = ComponentName(this, VolumeGuardAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentName = ComponentName.unflattenFromString(splitter.next())
            if (componentName == expectedComponent) {
                return true
            }
        }
        return false
    }
}
