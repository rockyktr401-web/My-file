package com.example.maya.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Privacy-first Accessibility Service used ONLY for explicit user commands:
 * - scrollUp()
 * - scrollDown()
 * - goBack()
 * - goHome()
 * - lockScreen() (Android 9+ / 12+)
 *
 * `android:canRetrieveWindowContent="false"` is enforced in XML so this service
 * can NEVER inspect OTPs, SMS, passwords, banking notifications, or chat text.
 */
class MayaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        Log.d(TAG, "MayaAccessibilityService connected (window content reading disabled).")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally NO-OP. We never read screen events or text for privacy.
    }

    override fun onInterrupt() {
        // No ongoing state to interrupt.
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        _isConnected.value = false
    }

    fun performScroll(down: Boolean): Boolean {
        val dm = resources.displayMetrics
        val centerX = dm.widthPixels * 0.5f
        val startY = if (down) dm.heightPixels * 0.72f else dm.heightPixels * 0.30f
        val endY = if (down) dm.heightPixels * 0.25f else dm.heightPixels * 0.75f

        val path = Path().apply {
            moveTo(centerX, startY)
            lineTo(centerX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 280L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    companion object {
        private const val TAG = "MayaAccessibility"
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        @Volatile
        var instance: MayaAccessibilityService? = null
            private set
    }
}
