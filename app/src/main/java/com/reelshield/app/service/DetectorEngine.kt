package com.reelshield.app.service

import android.view.accessibility.AccessibilityNodeInfo

object DetectorEngine {

    const val PKG_YOUTUBE = "com.google.android.youtube"
    const val PKG_INSTAGRAM = "com.instagram.android"
    const val PKG_FACEBOOK = "com.facebook.katana"
    const val PKG_TIKTOK_GLOBAL = "com.zhiliaoapp.musically"
    const val PKG_TIKTOK_ASIAN = "com.ss.android.ugc.trill"

    /**
     * Inspects whether the active screen or window represents a short-form vertical video (Shorts/Reels).
     */
    fun isShortFormVideoScreen(
        packageName: String?,
        rootNode: AccessibilityNodeInfo?,
        className: CharSequence?
    ): Boolean {
        if (packageName == null || rootNode == null) return false

        return when (packageName) {
            PKG_YOUTUBE -> checkYoutubeShorts(rootNode, className)
            PKG_INSTAGRAM -> checkInstagramReels(rootNode, className)
            PKG_FACEBOOK -> checkFacebookReels(rootNode, className)
            PKG_TIKTOK_GLOBAL, PKG_TIKTOK_ASIAN -> true // TikTok's primary UI is exclusively short video
            else -> false
        }
    }

    private fun checkYoutubeShorts(rootNode: AccessibilityNodeInfo, className: CharSequence?): Boolean {
        // Check 1: Class name signatures of YouTube reel watch fragment
        val classStr = className?.toString().orEmpty()
        if (classStr.contains("Reel", ignoreCase = true) ||
            classStr.contains("Shorts", ignoreCase = true)
        ) {
            return true
        }

        // Check 2: Well-known YouTube Shorts view IDs
        val knownShortsViewIds = listOf(
            "reel_player_overlay",
            "reel_recycler",
            "shorts_container",
            "reel_watch_fragment_container",
            "accessibility_shorts_player",
            "shorts_shelf",
            "pivot_bar_shorts_tab",
            "reel_player_page"
        )

        for (id in knownShortsViewIds) {
            val nodes = rootNode.findAccessibilityNodeInfosByViewId("com.google.android.youtube:id/$id")
            if (nodes.isNotEmpty()) return true
        }

        // Check 3: Traverse active hierarchy for "Shorts" action descriptors
        return searchNodeRecursively(rootNode, depth = 0, maxDepth = 4) { node ->
            val text = node.text?.toString() ?: ""
            val desc = node.contentDescription?.toString() ?: ""
            val viewId = node.viewIdResourceName ?: ""

            viewId.contains("reel", ignoreCase = true) ||
            viewId.contains("shorts", ignoreCase = true) ||
            (desc.equals("Shorts", ignoreCase = true) && node.isClickable.not()) ||
            desc.contains("Sound used in this Short", ignoreCase = true) ||
            desc.contains("Shorts remix", ignoreCase = true)
        }
    }

    private fun checkInstagramReels(rootNode: AccessibilityNodeInfo, className: CharSequence?): Boolean {
        val classStr = className?.toString().orEmpty()
        if (classStr.contains("ClipsViewer", ignoreCase = true) ||
            classStr.contains("ReelViewer", ignoreCase = true)
        ) {
            return true
        }

        // Check well-known Instagram Reels view IDs
        val knownReelsViewIds = listOf(
            "clips_viewer",
            "clips_video_container",
            "clips_swipe_refresh_container",
            "feed_reels_tab",
            "reel_viewer_container",
            "clips_media_item_container",
            "clips_author_container",
            "reel_viewer_media_container"
        )

        for (id in knownReelsViewIds) {
            val nodes = rootNode.findAccessibilityNodeInfosByViewId("com.instagram.android:id/$id")
            if (nodes.isNotEmpty()) return true
        }

        // Check recursively for clips indicators
        return searchNodeRecursively(rootNode, depth = 0, maxDepth = 4) { node ->
            val viewId = node.viewIdResourceName ?: ""
            val desc = node.contentDescription?.toString() ?: ""

            viewId.contains("clips_viewer", ignoreCase = true) ||
            viewId.contains("reel_viewer", ignoreCase = true) ||
            desc.contains("Audio used in reel", ignoreCase = true) ||
            desc.contains("Reels video player", ignoreCase = true)
        }
    }

    private fun checkFacebookReels(rootNode: AccessibilityNodeInfo, className: CharSequence?): Boolean {
        val classStr = className?.toString().orEmpty()
        if (classStr.contains("FbShorts", ignoreCase = true) ||
            classStr.contains("ReelsViewer", ignoreCase = true)
        ) {
            return true
        }

        val knownIds = listOf(
            "fb_shorts_container",
            "reels_viewer_container",
            "fb_shorts_viewer_fragment"
        )
        for (id in knownIds) {
            val nodes = rootNode.findAccessibilityNodeInfosByViewId("com.facebook.katana:id/$id")
            if (nodes.isNotEmpty()) return true
        }

        return searchNodeRecursively(rootNode, depth = 0, maxDepth = 3) { node ->
            val viewId = node.viewIdResourceName ?: ""
            viewId.contains("fb_shorts", ignoreCase = true) ||
            viewId.contains("reel", ignoreCase = true)
        }
    }

    private fun searchNodeRecursively(
        node: AccessibilityNodeInfo?,
        depth: Int,
        maxDepth: Int,
        matcher: (AccessibilityNodeInfo) -> Boolean
    ): Boolean {
        if (node == null || depth > maxDepth) return false
        if (matcher(node)) return true

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (searchNodeRecursively(child, depth + 1, maxDepth, matcher)) {
                return true
            }
        }
        return false
    }
}
