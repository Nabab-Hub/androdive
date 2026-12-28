package com.androdive.app.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.roundToInt

/**
 * Manages two WindowManager overlays:
 * 1. A draggable floating control pill (status, mute, pause/takeover, stop).
 * 2. A non-touchable visual annotation layer for Skydive-style tap rings and highlights.
 */
class OverlayManager(
    private val context: Context,
    private val onToggleMute: () -> Boolean,
    private val onTogglePause: () -> Boolean,
    private val onStopSession: () -> Unit
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var controlView: LinearLayout? = null
    private var controlParams: WindowManager.LayoutParams? = null
    private var statusText: TextView? = null
    private var muteBtn: TextView? = null
    private var pauseBtn: TextView? = null
    private var annotationView: AnnotationCanvasView? = null

    fun show() {
        mainHandler.post {
            if (annotationView == null) {
                val canvasView = AnnotationCanvasView(context)
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                )
                windowManager.addView(canvasView, params)
                annotationView = canvasView
            }

            if (controlView == null) {
                buildControlPill()
            }
        }
    }

    fun hide() {
        mainHandler.post {
            controlView?.let { runCatching { windowManager.removeView(it) } }
            controlView = null
            annotationView?.let { runCatching { windowManager.removeView(it) } }
            annotationView = null
        }
    }

    fun updateStatus(label: String) {
        mainHandler.post {
            statusText?.text = label
        }
    }

    /**
     * Displays a brief tap ring animation at normalized (0..1000) coordinates.
     */
    fun showTapIndicator(normX: Int, normY: Int, label: String? = null) {
        mainHandler.post {
            annotationView?.showIndicator(normX, normY, label, isHighlight = false)
        }
    }

    /**
     * Displays a temporary animated highlight ring with a text label at normalized coordinates.
     */
    fun showHighlight(normX: Int, normY: Int, label: String) {
        mainHandler.post {
            annotationView?.showIndicator(normX, normY, label, isHighlight = true)
        }
    }

    private fun buildControlPill() {
        val dp = context.resources.displayMetrics.density
        val padH = (12 * dp).roundToInt()
        val padV = (8 * dp).roundToInt()

        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(padH, padV, padH, padV)
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E6141824"))
                cornerRadius = 28 * dp
                setStroke((1 * dp).roundToInt(), Color.parseColor("#4D7C9EFF"))
            }
            elevation = 8 * dp
        }

        val status = TextView(context).apply {
            text = "● Live"
            setTextColor(Color.parseColor("#5CE0A0"))
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, (10 * dp).roundToInt(), 0)
        }
        statusText = status

        val mute = makePillButton("Mic", "#252B3D", dp) {
            val nowMuted = onToggleMute()
            muteBtn?.text = if (nowMuted) "Muted" else "Mic"
        }
        muteBtn = mute

        val pause = makePillButton("Pause", "#252B3D", dp) {
            val nowPaused = onTogglePause()
            pauseBtn?.text = if (nowPaused) "Resume" else "Pause"
            updateStatus(if (nowPaused) "● Paused" else "● Live")
        }
        pauseBtn = pause

        val stop = makePillButton("✕", "#7A2030", dp) {
            onStopSession()
        }

        pill.addView(status)
        pill.addView(mute)
        pill.addView(pause)
        pill.addView(stop)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * dp).roundToInt()
            y = (72 * dp).roundToInt()
        }

        attachDragBehavior(pill, params)
        windowManager.addView(pill, params)
        controlView = pill
        controlParams = params
    }

    private fun makePillButton(
        text: String,
        bgHex: String,
        dp: Float,
        onClick: () -> Unit
    ): TextView {
        return TextView(context).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setPadding((10 * dp).roundToInt(), (5 * dp).roundToInt(), (10 * dp).roundToInt(), (5 * dp).roundToInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = 16 * dp
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = (6 * dp).roundToInt()
            }
            layoutParams = lp
            setOnClickListener { onClick() }
        }
    }

    private fun attachDragBehavior(view: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).roundToInt()
                    val dy = (event.rawY - touchY).roundToInt()
                    if (dx * dx + dy * dy > 36) {
                        moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        runCatching { windowManager.updateViewLayout(view, params) }
                        true
                    } else {
                        false
                    }
                }
                MotionEvent.ACTION_UP -> moved
                else -> false
            }
        }
    }

    private class AnnotationCanvasView(context: Context) : View(context) {
        private data class Indicator(
            val normX: Int,
            val normY: Int,
            val label: String?,
            val isHighlight: Boolean,
            val expiresAt: Long
        )

        private val indicators = mutableListOf<Indicator>()
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
        }
        private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CC141824")
            style = Paint.Style.FILL
        }

        private val cleanupRunnable = object : Runnable {
            override fun run() {
                val now = System.currentTimeMillis()
                indicators.removeAll { it.expiresAt <= now }
                invalidate()
                if (indicators.isNotEmpty()) {
                    postDelayed(this, 100L)
                }
            }
        }

        fun showIndicator(normX: Int, normY: Int, label: String?, isHighlight: Boolean) {
            val ttl = if (isHighlight) 2400L else 900L
            indicators.add(Indicator(normX, normY, label, isHighlight, System.currentTimeMillis() + ttl))
            removeCallbacks(cleanupRunnable)
            post(cleanupRunnable)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val now = System.currentTimeMillis()
            for (item in indicators) {
                if (item.expiresAt <= now) continue
                val cx = (item.normX.coerceIn(0, 1000) / 1000f) * width
                val cy = (item.normY.coerceIn(0, 1000) / 1000f) * height
                val radius = if (item.isHighlight) 54f else 38f

                ringPaint.color = if (item.isHighlight) {
                    Color.parseColor("#FF5CE0A0")
                } else {
                    Color.parseColor("#FF6EA8FE")
                }
                fillPaint.color = if (item.isHighlight) {
                    Color.parseColor("#335CE0A0")
                } else {
                    Color.parseColor("#446EA8FE")
                }

                canvas.drawCircle(cx, cy, radius, fillPaint)
                canvas.drawCircle(cx, cy, radius, ringPaint)

                if (!item.label.isNullOrBlank()) {
                    val textW = textPaint.measureText(item.label)
                    val pad = 16f
                    val left = (cx - textW / 2f - pad).coerceIn(16f, width - textW - pad * 2 - 16f)
                    val top = (cy - radius - 64f).coerceAtLeast(24f)
                    canvas.drawRoundRect(
                        left,
                        top,
                        left + textW + pad * 2,
                        top + 50f,
                        18f,
                        18f,
                        labelBgPaint
                    )
                    canvas.drawText(item.label, left + pad, top + 36f, textPaint)
                }
            }
        }
    }
}
