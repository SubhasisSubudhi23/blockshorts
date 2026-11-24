package com.reelshield.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reelshield.app.data.PreferenceManager

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return

        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val prefs = PreferenceManager(context)
            prefs.checkDailyReset()
        }
    }
}
