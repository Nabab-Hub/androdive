package com.androdive.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.CompletableDeferred

/**
 * Accessibility service that executes real-time touch gestures, text entry, and
 * system navigation actions on behalf of the Gemini Live agent.
 */
class AndrodiveAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen state is streamed visually via MediaProjection.
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    private fun screenSize(): Pair<Int, Int> {
        val metrics = resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun toPixelX(normX: Int): Float {
        val (w, _) = screenSize()
        return (normX.coerceIn(0, 1000) / 1000f) * w
    }

    private fun toPixelY(normY: Int): Float {
        val (_, h) = screenSize()
        return (normY.coerceIn(0, 1000) / 1000f) * h
    }

    /**
     * Dispatches a single tap gesture at normalized (0..1000) coordinates.
     */
    suspend fun tap(normX: Int, normY: Int): Boolean {
        return dispatchPath(
            path = Path().apply { moveTo(toPixelX(normX), toPixelY(normY)) },
            durationMs = 60L
        )
    }

    suspend fun longPress(normX: Int, normY: Int, durationMs: Long = 600L): Boolean {
        return dispatchPath(
            path = Path().apply { moveTo(toPixelX(normX), toPixelY(normY)) },
            durationMs = durationMs.coerceIn(300L, 2000L)
        )
    }

    /**
     * Dispatches a swipe gesture between normalized (0..1000) start and end points.
     */
    suspend fun swipe(
        startX: Int,
        startY: Int,
        endX: Int,
        endY: Int,
        durationMs: Long = 300L
    ): Boolean {
        val path = Path().apply {
            moveTo(toPixelX(startX), toPixelY(startY))
            lineTo(toPixelX(endX), toPixelY(endY))
        }
        return dispatchPath(path, durationMs.coerceIn(100L, 2000L))
    }

    /**
     * Sets text on the currently focused editable AccessibilityNodeInfo.
     */
    fun typeText(text: String): Boolean {
        val focused = findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: rootInActiveWindow?.findFocusedEditable()
            ?: return false

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return focused.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    fun pressBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)
    fun pressHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)
    fun openRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)
    fun openNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    private suspend fun dispatchPath(path: Path, durationMs: Long): Boolean {
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
            .build()

        val deferred = CompletableDeferred<Boolean>()
        val accepted = dispatchGesture(
            gesture,
            object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    deferred.complete(true)
                }

                override fun onCancelled(gestureDescription: GestureDescription?) {
                    deferred.complete(false)
                }
            },
            null
        )
        if (!accepted) {
            deferred.complete(false)
        }
        return deferred.await()
    }

    private fun AccessibilityNodeInfo.findFocusedEditable(): AccessibilityNodeInfo? {
        if (isEditable && isFocused) return this
        for (i in 0 until childCount) {
            val match = getChild(i)?.findFocusedEditable()
            if (match != null) return match
        }
        return null
    }

    companion object {
        @Volatile
        var instance: AndrodiveAccessibilityService? = null
            private set

        val isEnabled: Boolean
            get() = instance != null
    }
}
