package com.reelshield.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.reelshield.app.R
import com.reelshield.app.data.PreferenceManager
import com.reelshield.app.databinding.ActivityMainBinding
import com.reelshield.app.service.ShortsBlockerAccessibilityService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PreferenceManager(this)

        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        updateServiceStatus()
        updateStats()
        loadPreferencesIntoUi()
    }

    private fun setupListeners() {
        binding.btnEnableService.setOnClickListener {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
        }

        binding.rgQuotaMode.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.rbSwipeLimit -> {
                    prefs.restrictionMode = PreferenceManager.MODE_SWIPE_LIMIT
                    binding.layoutSliderContainer.visibility = View.VISIBLE
                    configureSliderForSwipes()
                }
                R.id.rbTimeLimit -> {
                    prefs.restrictionMode = PreferenceManager.MODE_TIME_LIMIT
                    binding.layoutSliderContainer.visibility = View.VISIBLE
                    configureSliderForTime()
                }
                R.id.rbStrict -> {
                    prefs.restrictionMode = PreferenceManager.MODE_STRICT
                    binding.layoutSliderContainer.visibility = View.GONE
                }
            }
            updateStats()
        }

        binding.sliderQuota.addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener

            val intValue = value.toInt()
            when (prefs.restrictionMode) {
                PreferenceManager.MODE_SWIPE_LIMIT -> {
                    prefs.dailySwipeLimit = intValue
                    binding.tvQuotaValueLabel.text = getString(R.string.swipes_label, intValue)
                }
                PreferenceManager.MODE_TIME_LIMIT -> {
                    prefs.dailyTimeLimitMinutes = intValue
                    binding.tvQuotaValueLabel.text = getString(R.string.minutes_label, intValue)
                }
            }
            updateStats()
        }

        // Platform switches
        binding.switchYoutube.setOnCheckedChangeListener { _, isChecked ->
            prefs.isYoutubeEnabled = isChecked
        }
        binding.switchInstagram.setOnCheckedChangeListener { _, isChecked ->
            prefs.isInstagramEnabled = isChecked
        }
        binding.switchFacebook.setOnCheckedChangeListener { _, isChecked ->
            prefs.isFacebookEnabled = isChecked
        }
        binding.switchTiktok.setOnCheckedChangeListener { _, isChecked ->
            prefs.isTiktokEnabled = isChecked
        }

        binding.btnResetStats.setOnClickListener {
            prefs.manualResetStats()
            updateStats()
        }
    }

    private fun loadPreferencesIntoUi() {
        when (prefs.restrictionMode) {
            PreferenceManager.MODE_SWIPE_LIMIT -> {
                binding.rbSwipeLimit.isChecked = true
                binding.layoutSliderContainer.visibility = View.VISIBLE
                configureSliderForSwipes()
            }
            PreferenceManager.MODE_TIME_LIMIT -> {
                binding.rbTimeLimit.isChecked = true
                binding.layoutSliderContainer.visibility = View.VISIBLE
                configureSliderForTime()
            }
            PreferenceManager.MODE_STRICT -> {
                binding.rbStrict.isChecked = true
                binding.layoutSliderContainer.visibility = View.GONE
            }
        }

        binding.switchYoutube.isChecked = prefs.isYoutubeEnabled
        binding.switchInstagram.isChecked = prefs.isInstagramEnabled
        binding.switchFacebook.isChecked = prefs.isFacebookEnabled
        binding.switchTiktok.isChecked = prefs.isTiktokEnabled
    }

    private fun configureSliderForSwipes() {
        binding.sliderQuota.valueFrom = 1.0f
        binding.sliderQuota.valueTo = 30.0f
        val current = prefs.dailySwipeLimit.toFloat().coerceIn(1.0f, 30.0f)
        binding.sliderQuota.value = current
        binding.tvQuotaValueLabel.text = getString(R.string.swipes_label, current.toInt())
    }

    private fun configureSliderForTime() {
        binding.sliderQuota.valueFrom = 1.0f
        binding.sliderQuota.valueTo = 60.0f
        val current = prefs.dailyTimeLimitMinutes.toFloat().coerceIn(1.0f, 60.0f)
        binding.sliderQuota.value = current
        binding.tvQuotaValueLabel.text = getString(R.string.minutes_label, current.toInt())
    }

    private fun updateStats() {
        val usedSwipes = prefs.todaySwipesUsed
        val limitSwipes = prefs.dailySwipeLimit
        val usedSeconds = prefs.todaySecondsUsed
        val usedMinutes = usedSeconds / 60
        val limitMinutes = prefs.dailyTimeLimitMinutes

        when (prefs.restrictionMode) {
            PreferenceManager.MODE_SWIPE_LIMIT -> {
                binding.tvStatUsage.text = getString(R.string.stat_swipes_used, usedSwipes, limitSwipes)
            }
            PreferenceManager.MODE_TIME_LIMIT -> {
                binding.tvStatUsage.text = getString(R.string.stat_time_used, usedMinutes, limitMinutes)
            }
            PreferenceManager.MODE_STRICT -> {
                binding.tvStatUsage.text = getString(R.string.mode_strict)
            }
        }

        binding.tvStatBlocks.text = getString(R.string.stat_blocks_triggered, prefs.todayBlocksTriggered)
    }

    private fun updateServiceStatus() {
        val isEnabled = isAccessibilityServiceEnabled(this, ShortsBlockerAccessibilityService::class.java)

        if (isEnabled) {
            binding.viewStatusDot.setBackgroundColor(getColor(R.color.secondary))
            binding.tvStatusTitle.text = getString(R.string.status_protected)
            binding.tvStatusDesc.text = getString(R.string.service_active_desc)
            binding.btnEnableService.visibility = View.GONE
        } else {
            binding.viewStatusDot.setBackgroundColor(getColor(R.color.danger))
            binding.tvStatusTitle.text = getString(R.string.status_inactive)
            binding.tvStatusDesc.text = getString(R.string.service_inactive_desc)
            binding.btnEnableService.visibility = View.VISIBLE
        }
    }

    private fun isAccessibilityServiceEnabled(
        context: Context,
        serviceClass: Class<out android.accessibilityservice.AccessibilityService>
    ): Boolean {
        val expectedComponentName = "${context.packageName}/${serviceClass.name}"
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServices)

        while (colonSplitter.hasNext()) {
            val componentName = colonSplitter.next()
            if (componentName.equals(expectedComponentName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}
