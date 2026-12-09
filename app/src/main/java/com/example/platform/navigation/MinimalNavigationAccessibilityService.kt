package com.example.platform.navigation

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.core.preferences.MinimalPreferencesRepository
import com.example.core.preferences.NavigationBarPreference
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Privacy-first, 100% opt-in Navigation Assist Accessibility Service.
 *
 * Designed specifically so users on Xiaomi MIUI / HyperOS and other OEMs that force 3-button
 * navigation on third-party launchers can still enjoy full-screen Gesture Navigation (left/right
 * edge Back swipe, bottom pill Home & Recents) across every app.
 *
 * Privacy guarantee: `canRetrieveWindowContent="false"` — this service never reads screen text,
 * notifications, or passwords; it solely dispatches system Back, Home, and Recents actions.
 */
class MinimalNavigationAccessibilityService : AccessibilityService() {

    private var windowManager: WindowManager? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var prefsJob: Job? = null

    private var leftHandle: View? = null
    private var rightHandle: View? = null
    private var bottomHandle: View? = null
    private var handlesAttached = false
    private var hapticsEnabled = true

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _serviceRunning.value = true
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager

        val repo = MinimalPreferencesRepository(applicationContext)
        prefsJob?.cancel()
        prefsJob = serviceScope.launch {
            repo.preferencesFlow.collect { prefs ->
                hapticsEnabled = prefs.hapticsEnabled
                val shouldAttach = prefs.navigationMode == NavigationBarPreference.GESTURES &&
                    prefs.enableSystemWideEdgeGestures
                if (shouldAttach) {
                    attachGestureHandlesIfNeeded()
                } else {
                    detachGestureHandles()
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: this service never inspects window contents or UI events.
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onDestroy() {
        detachGestureHandles()
        prefsJob?.cancel()
        serviceScope.cancel()
        if (instance === this) {
            instance = null
        }
        _serviceRunning.value = false
        super.onDestroy()
    }

    private fun dp(value: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value,
        resources.displayMetrics
    ).toInt()

    private fun overlayLayoutParams(
        widthPx: Int,
        heightPx: Int,
        gravity: Int,
        yOffsetPx: Int = 0
    ): WindowManager.LayoutParams {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
        }
        return WindowManager.LayoutParams(
            widthPx,
            heightPx,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            this.gravity = gravity
            this.y = yOffsetPx
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachGestureHandlesIfNeeded() {
        if (handlesAttached) return
        val wm = windowManager ?: return
        val screenHeight = resources.displayMetrics.heightPixels
        val edgeHeight = (screenHeight * 0.52f).toInt().coerceAtLeast(dp(220f))
        val edgeWidth = dp(18f)
        val swipeThresholdPx = dp(34f).toFloat()

        // Left edge inward swipe -> Back
        val left = View(this).apply {
            contentDescription = "Minimal left back gesture edge"
            var startX = 0f
            var startY = 0f
            var triggered = false
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = ev.rawX
                        startY = ev.rawY
                        triggered = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = ev.rawX - startX
                        val dy = abs(ev.rawY - startY)
                        if (!triggered && dx > swipeThresholdPx && dx > dy * 1.2f) {
                            triggered = true
                            triggerHaptic(v)
                            performGlobalAction(GLOBAL_ACTION_BACK)
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        // Right edge inward swipe -> Back
        val right = View(this).apply {
            contentDescription = "Minimal right back gesture edge"
            var startX = 0f
            var startY = 0f
            var triggered = false
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = ev.rawX
                        startY = ev.rawY
                        triggered = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = startX - ev.rawX
                        val dy = abs(ev.rawY - startY)
                        if (!triggered && dx > swipeThresholdPx && dx > dy * 1.2f) {
                            triggered = true
                            triggerHaptic(v)
                            performGlobalAction(GLOBAL_ACTION_BACK)
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        // Bottom center pill strip: quick swipe up -> Home; swipe up & hold -> Recents
        val bottom = View(this).apply {
            contentDescription = "Minimal bottom home and recents gesture bar"
            var startX = 0f
            var startY = 0f
            var downTime = 0L
            var recentsFired = false
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = ev.rawX
                        startY = ev.rawY
                        downTime = ev.eventTime
                        recentsFired = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val upDist = startY - ev.rawY
                        val heldMs = ev.eventTime - downTime
                        if (!recentsFired && upDist > swipeThresholdPx * 1.15f && heldMs >= 260L) {
                            recentsFired = true
                            triggerHaptic(v)
                            performGlobalAction(GLOBAL_ACTION_RECENTS)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        val upDist = startY - ev.rawY
                        val horiz = abs(ev.rawX - startX)
                        if (!recentsFired && upDist > swipeThresholdPx && upDist > horiz * 1.1f) {
                            triggerHaptic(v)
                            performGlobalAction(GLOBAL_ACTION_HOME)
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        runCatching {
            wm.addView(left, overlayLayoutParams(edgeWidth, edgeHeight, Gravity.START or Gravity.BOTTOM, dp(56f)))
            wm.addView(right, overlayLayoutParams(edgeWidth, edgeHeight, Gravity.END or Gravity.BOTTOM, dp(56f)))
            wm.addView(bottom, overlayLayoutParams(dp(136f), dp(18f), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0))
            leftHandle = left
            rightHandle = right
            bottomHandle = bottom
            handlesAttached = true
        }.onFailure {
            detachGestureHandles()
        }
    }

    private fun detachGestureHandles() {
        val wm = windowManager
        listOf(leftHandle, rightHandle, bottomHandle).forEach { view ->
            if (view != null && wm != null) {
                runCatching { wm.removeViewImmediate(view) }
            }
        }
        leftHandle = null
        rightHandle = null
        bottomHandle = null
        handlesAttached = false
    }

    private fun triggerHaptic(view: View) {
        if (hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    companion object {
        @Volatile
        private var instance: MinimalNavigationAccessibilityService? = null

        private val _serviceRunning = MutableStateFlow(false)
        val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

        val isRunning: Boolean
            get() = instance != null

        fun performBackAction(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_BACK) ?: false

        fun performHomeAction(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false

        fun performRecentsAction(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_RECENTS) ?: false

        fun performNotificationsAction(): Boolean =
            instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) ?: false
    }
}
