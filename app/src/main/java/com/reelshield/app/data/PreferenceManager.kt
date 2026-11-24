package com.reelshield.app.data

import android.content.Context
import android.content.SharedPreferences
import java.util.Calendar

class PreferenceManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("reel_shield_prefs", Context.MODE_PRIVATE)

    companion object {
        const val MODE_SWIPE_LIMIT = 0
        const val MODE_TIME_LIMIT = 1
        const val MODE_STRICT = 2

        private const val KEY_MODE = "restriction_mode"
        private const val KEY_SWIPE_LIMIT = "daily_swipe_limit"
        private const val KEY_TIME_LIMIT_MIN = "daily_time_limit_min"

        private const val KEY_TODAY_SWIPES = "today_swipes_used"
        private const val KEY_TODAY_SECONDS = "today_seconds_used"
        private const val KEY_TODAY_BLOCKS = "today_blocks_triggered"
        private const val KEY_LAST_DAY = "last_day_of_year"
        private const val KEY_LAST_YEAR = "last_year"

        private const val KEY_ENABLE_YOUTUBE = "enable_youtube"
        private const val KEY_ENABLE_INSTAGRAM = "enable_instagram"
        private const val KEY_ENABLE_FACEBOOK = "enable_facebook"
        private const val KEY_ENABLE_TIKTOK = "enable_tiktok"

        private const val KEY_SNOOZE_UNTIL = "snooze_until_timestamp"
    }

    init {
        checkDailyReset()
    }

    fun checkDailyReset() {
        val calendar = Calendar.getInstance()
        val currentDay = calendar.get(Calendar.DAY_OF_YEAR)
        val currentYear = calendar.get(Calendar.YEAR)

        val lastDay = prefs.getInt(KEY_LAST_DAY, -1)
        val lastYear = prefs.getInt(KEY_LAST_YEAR, -1)

        if (currentDay != lastDay || currentYear != lastYear) {
            // New day: reset usage counters
            prefs.edit()
                .putInt(KEY_TODAY_SWIPES, 0)
                .putInt(KEY_TODAY_SECONDS, 0)
                .putInt(KEY_TODAY_BLOCKS, 0)
                .putInt(KEY_LAST_DAY, currentDay)
                .putInt(KEY_LAST_YEAR, currentYear)
                .apply()
        }
    }

    fun manualResetStats() {
        prefs.edit()
            .putInt(KEY_TODAY_SWIPES, 0)
            .putInt(KEY_TODAY_SECONDS, 0)
            .apply()
    }

    var restrictionMode: Int
        get() = prefs.getInt(KEY_MODE, MODE_SWIPE_LIMIT)
        set(value) = prefs.edit().putInt(KEY_MODE, value).apply()

    var dailySwipeLimit: Int
        get() = prefs.getInt(KEY_SWIPE_LIMIT, 5)
        set(value) = prefs.edit().putInt(KEY_SWIPE_LIMIT, value).apply()

    var dailyTimeLimitMinutes: Int
        get() = prefs.getInt(KEY_TIME_LIMIT_MIN, 5)
        set(value) = prefs.edit().putInt(KEY_TIME_LIMIT_MIN, value).apply()

    var todaySwipesUsed: Int
        get() {
            checkDailyReset()
            return prefs.getInt(KEY_TODAY_SWIPES, 0)
        }
        set(value) = prefs.edit().putInt(KEY_TODAY_SWIPES, value).apply()

    fun incrementSwipe() {
        checkDailyReset()
        todaySwipesUsed += 1
    }

    var todaySecondsUsed: Int
        get() {
            checkDailyReset()
            return prefs.getInt(KEY_TODAY_SECONDS, 0)
        }
        set(value) = prefs.edit().putInt(KEY_TODAY_SECONDS, value).apply()

    fun addSeconds(seconds: Int) {
        checkDailyReset()
        todaySecondsUsed += seconds
    }

    var todayBlocksTriggered: Int
        get() {
            checkDailyReset()
            return prefs.getInt(KEY_TODAY_BLOCKS, 0)
        }
        set(value) = prefs.edit().putInt(KEY_TODAY_BLOCKS, value).apply()

    fun incrementBlockCount() {
        checkDailyReset()
        todayBlocksTriggered += 1
    }

    // App toggles
    var isYoutubeEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_YOUTUBE, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_YOUTUBE, value).apply()

    var isInstagramEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_INSTAGRAM, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_INSTAGRAM, value).apply()

    var isFacebookEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_FACEBOOK, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_FACEBOOK, value).apply()

    var isTiktokEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLE_TIKTOK, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLE_TIKTOK, value).apply()

    // Snooze / Emergency Break
    fun snooze(minutes: Int) {
        val until = System.currentTimeMillis() + (minutes * 60 * 1000L)
        prefs.edit().putLong(KEY_SNOOZE_UNTIL, until).apply()
    }

    fun isSnoozed(): Boolean {
        val until = prefs.getLong(KEY_SNOOZE_UNTIL, 0L)
        return System.currentTimeMillis() < until
    }

    fun isQuotaExceeded(): Boolean {
        if (isSnoozed()) return false

        return when (restrictionMode) {
            MODE_STRICT -> true // In strict mode, any opening of Reels/Shorts is blocked
            MODE_SWIPE_LIMIT -> todaySwipesUsed >= dailySwipeLimit
            MODE_TIME_LIMIT -> (todaySecondsUsed / 60) >= dailyTimeLimitMinutes
            else -> false
        }
    }
}
