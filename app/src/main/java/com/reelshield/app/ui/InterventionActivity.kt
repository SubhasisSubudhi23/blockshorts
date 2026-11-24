package com.reelshield.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.reelshield.app.R
import com.reelshield.app.data.PreferenceManager
import com.reelshield.app.databinding.ActivityInterventionBinding

class InterventionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInterventionBinding
    private lateinit var prefs: PreferenceManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInterventionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = PreferenceManager(this)

        setFinishOnTouchOutside(false)

        val modeDesc = when (prefs.restrictionMode) {
            PreferenceManager.MODE_SWIPE_LIMIT -> {
                "Swipe limit (${prefs.dailySwipeLimit} swipes) exhausted for today."
            }
            PreferenceManager.MODE_TIME_LIMIT -> {
                "Time limit (${prefs.dailyTimeLimitMinutes} minutes) exhausted for today."
            }
            else -> {
                "Reels & Shorts are blocked under Zero Tolerance mode."
            }
        }
        binding.tvInterventionDetail.text = modeDesc

        binding.btnExit.setOnClickListener {
            // Eject user completely back to the device Home screen
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(homeIntent)
            finish()
        }

        binding.btnSnooze.setOnClickListener {
            prefs.snooze(5)
            Toast.makeText(this, "Emergency pause: 5 minutes granted.", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onBackPressed() {
        // Prevent back button from slipping back into the reel; send to Home
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }
}
