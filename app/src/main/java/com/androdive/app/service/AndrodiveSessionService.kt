package com.androdive.app.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.androdive.app.accessibility.AndrodiveAccessibilityService
import com.androdive.app.audio.AudioEngine
import com.androdive.app.capture.ScreenStreamer
import com.androdive.app.config.AndrodiveConfig
import com.androdive.app.live.GeminiLiveClient
import com.androdive.app.live.GeminiLiveListener
import com.androdive.app.live.ToolCallRequest
import com.androdive.app.overlay.OverlayManager
import com.androdive.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class SessionStatus {
    IDLE,
    CONNECTING,
    ACTIVE,
    PAUSED,
    ERROR
}

data class SessionUiState(
    val status: SessionStatus = SessionStatus.IDLE,
    val statusMessage: String = "Ready",
    val logs: List<String> = emptyList()
)

/**
 * Holds observable session status and live activity logs shared with the UI.
 */
object AndrodiveSessionState {
    private val _state = MutableStateFlow(SessionUiState())
    val state: StateFlow<SessionUiState> = _state.asStateFlow()

    @Volatile
    internal var activeService: AndrodiveSessionService? = null

    fun updateStatus(status: SessionStatus, message: String) {
        _state.update { it.copy(status = status, statusMessage = message) }
    }

    fun appendLog(entry: String) {
        _state.update { current ->
            val updated = (current.logs + entry).takeLast(60)
            current.copy(logs = updated)
        }
    }

    fun clearLogs() {
        _state.update { it.copy(logs = emptyList()) }
    }

    /**
     * Sends a user text prompt to Gemini Live and appends it to the activity log.
     */
    fun sendText(text: String) {
        activeService?.sendText(text)
    }
}

/**
 * Foreground service orchestrating screen capture, audio streaming, overlay controls,
 * Gemini Live WebSocket communication, and AccessibilityService tool execution.
 */
class AndrodiveSessionService : Service(), GeminiLiveListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var liveClient: GeminiLiveClient? = null
    private var screenStreamer: ScreenStreamer? = null
    private var audioEngine: AudioEngine? = null
    private var overlayManager: OverlayManager? = null

    @Volatile
    private var isPaused = false

    @Volatile
    private var rotationAttempts = 0

    private lateinit var config: AndrodiveConfig

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSession()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    AndrodiveSessionState.updateStatus(SessionStatus.ERROR, "Screen capture permission denied")
                    stopSelf()
                    return START_NOT_STICKY
                }

                startSession(resultCode, resultData)
            }
        }
        return START_NOT_STICKY
    }

    private fun startSession(resultCode: Int, resultData: Intent) {
        config = AndrodiveConfig(this)
        val initialKey = config.activeApiKey()
        if (initialKey.isNullOrBlank()) {
            AndrodiveSessionState.updateStatus(SessionStatus.ERROR, "Missing Gemini API key")
            stopSelf()
            return
        }
        rotationAttempts = 0

        AndrodiveSessionState.activeService = this
        AndrodiveSessionState.clearLogs()
        AndrodiveSessionState.updateStatus(SessionStatus.CONNECTING, "Connecting to Gemini Live...")

        createNotificationChannel()
        val notification = buildNotification("Androdive is active")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        overlayManager = OverlayManager(
            context = this,
            onToggleMute = {
                val engine = audioEngine ?: return@OverlayManager false
                engine.isMuted = !engine.isMuted
                AndrodiveSessionState.appendLog(if (engine.isMuted) "Mic muted" else "Mic unmuted")
                engine.isMuted
            },
            onTogglePause = {
                isPaused = !isPaused
                audioEngine?.isMuted = isPaused
                val msg = if (isPaused) "Paused (user takeover)" else "Live"
                AndrodiveSessionState.updateStatus(
                    if (isPaused) SessionStatus.PAUSED else SessionStatus.ACTIVE,
                    msg
                )
                AndrodiveSessionState.appendLog(msg)
                isPaused
            },
            onStopSession = { stopSession() }
        ).also {
            it.show()
            it.updateStatus("● Connecting")
        }

        val projectionManager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = projectionManager.getMediaProjection(resultCode, resultData)

        audioEngine = AudioEngine { pcmChunk ->
            if (!isPaused) {
                liveClient?.sendAudio(pcmChunk)
            }
        }

        screenStreamer = ScreenStreamer(
            context = this,
            mediaProjection = projection,
            fps = config.fps,
            onFrame = { jpeg ->
                if (!isPaused) {
                    liveClient?.sendVideoFrame(jpeg)
                }
            },
            onProjectionStopped = { stopSession() }
        )

        liveClient = GeminiLiveClient(
            apiKey = initialKey,
            proactiveVideo = config.proactiveVideo,
            listener = this
        ).also { it.connect() }
        AndrodiveSessionState.appendLog(
            "Using API key #${config.currentKeyIndex + 1} of ${config.apiKeys.size}"
        )
    }

    /**
     * Sends a user text prompt to Gemini Live and appends it to the activity log.
     */
    fun sendText(text: String) {
        if (text.isBlank()) return
        AndrodiveSessionState.appendLog("You: $text")
        scope.launch {
            liveClient?.sendText(text)
        }
    }

    override fun onSetupComplete() {
        rotationAttempts = 0
        AndrodiveSessionState.updateStatus(SessionStatus.ACTIVE, "Live with Gemini 4")
        AndrodiveSessionState.appendLog("Connected to Gemini 4 Live")
        overlayManager?.updateStatus("● Live")
        audioEngine?.start()
        screenStreamer?.start()
    }

    override fun onAudioOutput(pcm24k: ByteArray) {
        audioEngine?.enqueueOutputPcm(pcm24k)
    }

    override fun onInputTranscript(text: String) {
        AndrodiveSessionState.appendLog("You: $text")
    }

    override fun onOutputTranscript(text: String) {
        AndrodiveSessionState.appendLog("AI: $text")
    }

    override fun onInterrupted() {
        audioEngine?.clearPlayback()
    }

    override fun onToolCall(calls: List<ToolCallRequest>) {
        scope.launch {
            for (call in calls) {
                if (isPaused) {
                    liveClient?.sendToolResponse(
                        call.id,
                        call.name,
                        JSONObject().put("ok", false).put("error", "Session is paused by user")
                    )
                    continue
                }
                val result = executeToolCall(call)
                liveClient?.sendToolResponse(call.id, call.name, result)
            }
        }
    }

    private suspend fun executeToolCall(call: ToolCallRequest): JSONObject {
        val a11y = AndrodiveAccessibilityService.instance
        if (a11y == null && call.name != "highlight_area") {
            AndrodiveSessionState.appendLog("Tool failed (${call.name}): Accessibility disabled")
            return JSONObject()
                .put("ok", false)
                .put("error", "AccessibilityService is not enabled on the device")
        }

        return when (call.name) {
            "tap" -> {
                val x = call.args.optInt("x", 500)
                val y = call.args.optInt("y", 500)
                overlayManager?.showTapIndicator(x, y)
                val ok = a11y!!.tap(x, y)
                AndrodiveSessionState.appendLog("Action: tap($x, $y) -> $ok")
                JSONObject().put("ok", ok)
            }
            "long_press" -> {
                val x = call.args.optInt("x", 500)
                val y = call.args.optInt("y", 500)
                val dur = call.args.optLong("duration_ms", 600L)
                overlayManager?.showTapIndicator(x, y, "Hold")
                val ok = a11y!!.longPress(x, y, dur)
                AndrodiveSessionState.appendLog("Action: long_press($x, $y) -> $ok")
                JSONObject().put("ok", ok)
            }
            "swipe" -> {
                val sx = call.args.optInt("start_x", 500)
                val sy = call.args.optInt("start_y", 700)
                val ex = call.args.optInt("end_x", 500)
                val ey = call.args.optInt("end_y", 300)
                val dur = call.args.optLong("duration_ms", 300L)
                val ok = a11y!!.swipe(sx, sy, ex, ey, dur)
                AndrodiveSessionState.appendLog("Action: swipe($sx,$sy -> $ex,$ey) -> $ok")
                JSONObject().put("ok", ok)
            }
            "type_text" -> {
                val text = call.args.optString("text", "")
                val ok = a11y!!.typeText(text)
                AndrodiveSessionState.appendLog("Action: type_text(\"$text\") -> $ok")
                JSONObject().put("ok", ok)
            }
            "highlight_area" -> {
                val x = call.args.optInt("x", 500)
                val y = call.args.optInt("y", 500)
                val label = call.args.optString("label", "")
                overlayManager?.showHighlight(x, y, label)
                AndrodiveSessionState.appendLog("Highlight: $label ($x, $y)")
                JSONObject().put("ok", true)
            }
            "press_back" -> {
                val ok = a11y!!.pressBack()
                AndrodiveSessionState.appendLog("Action: press_back -> $ok")
                JSONObject().put("ok", ok)
            }
            "press_home" -> {
                val ok = a11y!!.pressHome()
                AndrodiveSessionState.appendLog("Action: press_home -> $ok")
                JSONObject().put("ok", ok)
            }
            "open_recents" -> {
                val ok = a11y!!.openRecents()
                AndrodiveSessionState.appendLog("Action: open_recents -> $ok")
                JSONObject().put("ok", ok)
            }
            else -> JSONObject().put("ok", false).put("error", "Unknown tool: ${call.name}")
        }
    }

    /**
     * Rotates to the next configured Gemini API key on quota exhaustion without stopping capture.
     */
    override fun onQuotaExhausted(reason: String) {
        val totalKeys = config.apiKeys.size
        if (totalKeys > 1 && rotationAttempts < totalKeys - 1) {
            val prevIdx = config.currentKeyIndex + 1
            val nextKey = config.rotateToNextKey()
            if (nextKey != null) {
                rotationAttempts++
                val nextIdx = config.currentKeyIndex + 1
                AndrodiveSessionState.appendLog(
                    "Key #$prevIdx exhausted ($reason) -> Rotating to Key #$nextIdx/$totalKeys"
                )
                AndrodiveSessionState.updateStatus(
                    SessionStatus.CONNECTING,
                    "Rotating to key #$nextIdx..."
                )
                overlayManager?.updateStatus("● Rotating key")
                liveClient?.close()
                liveClient = GeminiLiveClient(
                    apiKey = nextKey,
                    proactiveVideo = config.proactiveVideo,
                    listener = this
                ).also { it.connect() }
                return
            }
        }
        onError("All API keys exhausted: $reason")
    }

    override fun onError(message: String) {
        AndrodiveSessionState.updateStatus(SessionStatus.ERROR, message)
        AndrodiveSessionState.appendLog("Error: $message")
        stopSession(preserveStatus = true)
    }

    override fun onClosed(reason: String) {
        AndrodiveSessionState.appendLog("Disconnected: $reason")
        if (AndrodiveSessionState.state.value.status != SessionStatus.ERROR) {
            AndrodiveSessionState.updateStatus(SessionStatus.IDLE, "Disconnected")
        }
        stopSession(preserveStatus = true)
    }

    private fun stopSession(preserveStatus: Boolean = false) {
        if (AndrodiveSessionState.activeService === this) {
            AndrodiveSessionState.activeService = null
        }
        screenStreamer?.stop()
        screenStreamer = null
        audioEngine?.stop()
        audioEngine = null
        liveClient?.close()
        liveClient = null
        overlayManager?.hide()
        overlayManager = null
        if (!preserveStatus) {
            AndrodiveSessionState.updateStatus(SessionStatus.IDLE, "Ready")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Androdive Live Session",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, AndrodiveSessionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Androdive")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val ACTION_START = "com.androdive.app.action.START"
        const val ACTION_STOP = "com.androdive.app.action.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        private const val CHANNEL_ID = "androdive_live_channel"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, AndrodiveSessionService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AndrodiveSessionService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
