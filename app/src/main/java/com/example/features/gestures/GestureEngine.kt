package com.example.features.gestures

import com.example.core.preferences.GestureAction
import com.example.core.preferences.MinimalPreferences
import kotlin.math.abs

enum class HomeGestureType {
    SWIPE_UP,
    SWIPE_DOWN,
    SWIPE_LEFT,
    SWIPE_RIGHT,
    DOUBLE_TAP,
    LONG_PRESS
}

object GestureResolver {
    fun resolveAction(gesture: HomeGestureType, prefs: MinimalPreferences): GestureAction {
        return when (gesture) {
            HomeGestureType.SWIPE_UP -> prefs.swipeUpAction
            HomeGestureType.SWIPE_DOWN -> prefs.swipeDownAction
            HomeGestureType.SWIPE_LEFT -> prefs.swipeLeftAction
            HomeGestureType.SWIPE_RIGHT -> prefs.swipeRightAction
            HomeGestureType.DOUBLE_TAP -> prefs.doubleTapAction
            HomeGestureType.LONG_PRESS -> prefs.longPressAction
        }
    }

    /**
     * Classifies a drag delta into a directional swipe while ignoring tiny jitter
     * and respecting edge exclusion zones so Android system back/home navigation
     * is never intercepted.
     */
    fun classifySwipe(
        startX: Float,
        startY: Float,
        totalDragX: Float,
        totalDragY: Float,
        containerWidth: Float,
        containerHeight: Float,
        edgeExclusionPx: Float = 72f,
        thresholdPx: Float = 96f
    ): HomeGestureType? {
        if (containerWidth <= 0f || containerHeight <= 0f) return null
        // Respect Android system edge back gestures and bottom gesture pill
        if (startX < edgeExclusionPx || startX > containerWidth - edgeExclusionPx) return null
        if (startY > containerHeight - edgeExclusionPx * 1.4f) return null

        val absX = abs(totalDragX)
        val absY = abs(totalDragY)
        if (absX < thresholdPx && absY < thresholdPx) return null

        return if (absY >= absX) {
            if (totalDragY < 0f) HomeGestureType.SWIPE_UP else HomeGestureType.SWIPE_DOWN
        } else {
            if (totalDragX < 0f) HomeGestureType.SWIPE_LEFT else HomeGestureType.SWIPE_RIGHT
        }
    }
}
