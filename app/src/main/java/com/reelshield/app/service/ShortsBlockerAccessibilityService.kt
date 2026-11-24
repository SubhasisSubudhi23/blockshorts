package com.reelshield.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.reelshield.app.data.PreferenceManager
import com.reelshield.app.ui.InterventionActivity

class ShortsBlockerAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PreferenceManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var isInShortsView = false
    private var lastScreenCheckTime = 0L
    private var sessionStartTime = 0L
    private var lastScrollTime = 0L

    companion object {
        private const val TAG = "ShortsBlockerService"
        private const val CHECK_THROTTLE_MS = 300L
        private const val SCROLL_DEBOUNCE_MS = 400L
    }

    override fun onCreate() {
        super.onCreate()
        prefs = PreferenceManager(this)
        Log.d(TAG, "ShortsBlockerAccessibilityService created.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val pkgName = event.packageName?.toString() ?: return
        if (!isMonitoredPackage(pkgName)) return

        val eventType = event.eventType

        when (eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                evaluateScreen(pkgName, event.className)
            }

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                val now = System.currentTimeMillis()
                if (now - lastScrollTime > SCROLL_DEBOUNCE_MS) {
                    lastScrollTime = now
                    evaluateScreen(pkgName, event.className)

                    if (isInShortsView) {
                        prefs.incrementSwipe()
                        Log.d(TAG, "Swipe detected in Shorts/Reels! Total today: ${prefs.todaySwipesUsed}")
                        checkAndEnforceQuota()
                    }
                }
            }

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                val now = System.currentTimeMillis()
                if (now - lastScreenCheckTime > CHECK_THROTTLE_MS) {
                    lastScreenCheckTime = now
                    evaluateScreen(pkgName, event.className)
                }
            }
        }
    }

    private fun evaluateScreen(packageName: String, className: CharSequence?) {
        val rootNode = rootInActiveWindow ?: return
        val isShorts = DetectorEngine.isShortFormVideoScreen(packageName, rootNode, className)

        val now = System.currentTimeMillis()
        if (isShorts) {
            if (!isInShortsView) {
                // Just entered Shorts/Reels
                isInShortsView = true
                sessionStartTime = now
                Log.d(TAG, "Entered short video stream on $packageName")
            } else {
                // Accumulate elapsed seconds
                val elapsedSeconds = ((now - sessionStartTime) / 1000).toInt()
                if (elapsedSeconds > 0) {
                    prefs.addSeconds(elapsedSeconds)
                    sessionStartTime = now
                }
            }
            checkAndEnforceQuota()
        } else {
            if (isInShortsView) {
                // Just exited Shorts/Reels
                val elapsedSeconds = ((now - sessionStartTime) / 1000).toInt()
                if (elapsedSeconds > 0) {
                    prefs.addSeconds(elapsedSeconds)
                }
                isInShortsView = false
                Log.d(TAG, "Exited short video stream")
            }
        }
    }

    private fun checkAndEnforceQuota() {
        if (prefs.isQuotaExceeded()) {
            Log.d(TAG, "Quota exceeded! Triggering block & ejection.")
            prefs.incrementBlockCount()
            triggerEjection()
        }
    }

    private fun triggerEjection() {
        // 1. Send Back action immediately to dismiss reel overlay
        performGlobalAction(GLOBAL_ACTION_BACK)

        // 2. Fallback to Home after 250ms if user is still inside a full-screen feed
        mainHandler.postDelayed({
            if (isInShortsView) {
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        }, 250L)

        // 3. Provide tactile haptic warning
        vibrateFeedback()

        // 4. Launch Intervention overlay/dialog
        val intent = Intent(this, InterventionActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
        }
        startActivity(intent)
    }

    private fun vibrateFeedback() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                @Suppress("DEPRECATION")
                vibrator?.vibrate(150)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to vibrate: ${e.message}")
        }
    }

    private fun isMonitoredPackage(pkg: String): Boolean {
        return when (pkg) {
            DetectorEngine.PKG_YOUTUBE -> prefs.isYoutubeEnabled
            DetectorEngine.PKG_INSTAGRAM -> prefs.isInstagramEnabled
            DetectorEngine.PKG_FACEBOOK -> prefs.isFacebookEnabled
            DetectorEngine.PKG_TIKTOK_GLOBAL, DetectorEngine.PKG_TIKTOK_ASIAN -> prefs.isTiktokEnabled
            else -> false
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "ShortsBlockerAccessibilityService interrupted.")
        isInShortsView = false
    }

    override fun onDestroy() {
        super.onDestroy()
        isInShortsView = false
    }
}
