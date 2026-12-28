package com.androdive.app.live

import android.util.Base64
import com.androdive.app.config.AndrodiveConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class ToolCallRequest(
    val id: String,
    val name: String,
    val args: JSONObject
)

interface GeminiLiveListener {
    fun onSetupComplete()
    fun onAudioOutput(pcm24k: ByteArray)
    fun onInputTranscript(text: String)
    fun onOutputTranscript(text: String)
    fun onInterrupted()
    fun onToolCall(calls: List<ToolCallRequest>)
    fun onQuotaExhausted(reason: String)
    fun onError(message: String)
    fun onClosed(reason: String)
}

/**
 * WebSocket client for the Gemini Live API (BidiGenerateContent over v1beta).
 */
class GeminiLiveClient(
    private val apiKey: String,
    private val proactiveVideo: Boolean,
    private val listener: GeminiLiveListener
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private val setupCompleted = AtomicBoolean(false)

    fun connect() {
        val url =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$apiKey"
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                sendSetup(webSocket)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleServerMessage(text)
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                handleServerMessage(bytes.utf8())
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                setupCompleted.set(false)
                val code = response?.code ?: 0
                val detail = response?.message?.let { " ($it)" } ?: ""
                val msg = "${t.message ?: "WebSocket error"}$detail"
                if (isRotatableFailure(code, msg)) {
                    listener.onQuotaExhausted("HTTP $code: $msg")
                } else {
                    listener.onError(msg)
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                setupCompleted.set(false)
                val cleanReason = reason.ifBlank { "Closed ($code)" }
                if (code == 1008 || code == 1011 || code == 1013 || isRotatableFailure(code, cleanReason)) {
                    listener.onQuotaExhausted("WS $code: $cleanReason")
                } else {
                    listener.onClosed(cleanReason)
                }
            }
        })
    }

    /**
     * Sends a 16 kHz mono PCM audio chunk over the active Live WebSocket session.
     */
    fun sendAudio(pcm16k: ByteArray) {
        if (!setupCompleted.get()) return
        val b64 = Base64.encodeToString(pcm16k, Base64.NO_WRAP)
        val payload = JSONObject().put(
            "realtimeInput",
            JSONObject().put(
                "audio",
                JSONObject()
                    .put("mimeType", "audio/pcm;rate=16000")
                    .put("data", b64)
            )
        )
        webSocket?.send(payload.toString())
    }

    /**
     * Sends a JPEG-encoded screen frame over the active Live WebSocket session.
     */
    fun sendVideoFrame(jpegBytes: ByteArray) {
        if (!setupCompleted.get()) return
        val b64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val payload = JSONObject().put(
            "realtimeInput",
            JSONObject().put(
                "video",
                JSONObject()
                    .put("mimeType", "image/jpeg")
                    .put("data", b64)
            )
        )
        webSocket?.send(payload.toString())
    }

    /**
     * Sends a real-time text prompt mid-session without interrupting audio/video streams.
     */
    fun sendText(text: String) {
        if (!setupCompleted.get()) return
        val payload = JSONObject().put(
            "realtimeInput",
            JSONObject().put("text", text)
        )
        webSocket?.send(payload.toString())
    }

    /**
     * Sends the execution result of a model-requested function call back to Gemini Live.
     */
    fun sendToolResponse(id: String, name: String, result: JSONObject) {
        val responseObj = JSONObject()
            .put("id", id)
            .put("name", name)
            .put("response", result)

        val payload = JSONObject().put(
            "toolResponse",
            JSONObject().put(
                "functionResponses",
                JSONArray().put(responseObj)
            )
        )
        webSocket?.send(payload.toString())
    }

    fun close() {
        setupCompleted.set(false)
        runCatching { webSocket?.close(1000, "Session ended") }
        webSocket = null
        client.dispatcher.executorService.shutdown()
    }

    private fun sendSetup(ws: WebSocket) {
        val setup = JSONObject()
            .put("model", AndrodiveConfig.MODEL_NAME)
            .put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray().put("AUDIO"))
            )
            .put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", AndrodiveConfig.DEFAULT_SYSTEM_INSTRUCTION))
                )
            )
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())
            .put("tools", JSONArray().put(JSONObject().put("functionDeclarations", buildToolDeclarations())))

        if (proactiveVideo) {
            setup.put("proactivity", JSONObject().put("proactiveVideo", true))
        }

        ws.send(JSONObject().put("setup", setup).toString())
    }

    private fun handleServerMessage(raw: String) {
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return

        json.optJSONObject("error")?.let { err ->
            val code = err.optInt("code", 0)
            val status = err.optString("status")
            val message = err.optString("message", status.ifBlank { "Server error" })
            if (isRotatableFailure(code, "$status $message")) {
                listener.onQuotaExhausted(message)
            } else {
                listener.onError(message)
            }
            return
        }

        if (json.has("setupComplete")) {
            setupCompleted.set(true)
            listener.onSetupComplete()
        }

        json.optJSONObject("serverContent")?.let { content ->
            if (content.optBoolean("interrupted", false)) {
                listener.onInterrupted()
            }

            content.optJSONObject("modelTurn")
                ?.optJSONArray("parts")
                ?.let { parts ->
                    for (i in 0 until parts.length()) {
                        val part = parts.optJSONObject(i) ?: continue
                        val inlineData = part.optJSONObject("inlineData") ?: continue
                        val mime = inlineData.optString("mimeType")
                        val data = inlineData.optString("data")
                        if (mime.startsWith("audio/pcm") && data.isNotEmpty()) {
                            val pcm = Base64.decode(data, Base64.DEFAULT)
                            listener.onAudioOutput(pcm)
                        }
                    }
                }

            content.optJSONObject("inputTranscription")
                ?.optString("text")
                ?.takeIf { it.isNotBlank() }
                ?.let { listener.onInputTranscript(it) }

            content.optJSONObject("outputTranscription")
                ?.optString("text")
                ?.takeIf { it.isNotBlank() }
                ?.let { listener.onOutputTranscript(it) }
        }

        json.optJSONObject("toolCall")
            ?.optJSONArray("functionCalls")
            ?.let { callsArray ->
                val requests = buildList {
                    for (i in 0 until callsArray.length()) {
                        val fc = callsArray.optJSONObject(i) ?: continue
                        add(
                            ToolCallRequest(
                                id = fc.optString("id"),
                                name = fc.optString("name"),
                                args = fc.optJSONObject("args") ?: JSONObject()
                            )
                        )
                    }
                }
                if (requests.isNotEmpty()) {
                    listener.onToolCall(requests)
                }
            }
    }

    private fun buildToolDeclarations(): JSONArray {
        return JSONArray()
            .put(
                fn(
                    name = "tap",
                    description = "Tap at normalized screen coordinates (0..1000).",
                    params = mapOf(
                        "x" to intProp("Normalized X coordinate (0=left, 1000=right)"),
                        "y" to intProp("Normalized Y coordinate (0=top, 1000=bottom)")
                    ),
                    required = listOf("x", "y")
                )
            )
            .put(
                fn(
                    name = "long_press",
                    description = "Long-press at normalized screen coordinates (0..1000).",
                    params = mapOf(
                        "x" to intProp("Normalized X coordinate (0..1000)"),
                        "y" to intProp("Normalized Y coordinate (0..1000)"),
                        "duration_ms" to intProp("Press duration in milliseconds (default 600)")
                    ),
                    required = listOf("x", "y")
                )
            )
            .put(
                fn(
                    name = "swipe",
                    description = "Swipe or scroll from (start_x, start_y) to (end_x, end_y) in 0..1000 coordinates.",
                    params = mapOf(
                        "start_x" to intProp("Start X (0..1000)"),
                        "start_y" to intProp("Start Y (0..1000)"),
                        "end_x" to intProp("End X (0..1000)"),
                        "end_y" to intProp("End Y (0..1000)"),
                        "duration_ms" to intProp("Swipe duration in milliseconds (default 300)")
                    ),
                    required = listOf("start_x", "start_y", "end_x", "end_y")
                )
            )
            .put(
                fn(
                    name = "type_text",
                    description = "Type text into the currently focused input field.",
                    params = mapOf("text" to strProp("Text to enter")),
                    required = listOf("text")
                )
            )
            .put(
                fn(
                    name = "highlight_area",
                    description = "Draw a temporary visual highlight ring and optional label on the screen to guide the user.",
                    params = mapOf(
                        "x" to intProp("Normalized X coordinate (0..1000)"),
                        "y" to intProp("Normalized Y coordinate (0..1000)"),
                        "label" to strProp("Short label to display near the highlight")
                    ),
                    required = listOf("x", "y", "label")
                )
            )
            .put(fn("press_back", "Press the Android Back button.", emptyMap(), emptyList()))
            .put(fn("press_home", "Press the Android Home button.", emptyMap(), emptyList()))
            .put(fn("open_recents", "Open Android Recent Apps switcher.", emptyMap(), emptyList()))
    }

    private fun fn(
        name: String,
        description: String,
        params: Map<String, JSONObject>,
        required: List<String>
    ): JSONObject {
        val props = JSONObject()
        params.forEach { (k, v) -> props.put(k, v) }
        val schema = JSONObject()
            .put("type", "OBJECT")
            .put("properties", props)
        if (required.isNotEmpty()) {
            schema.put("required", JSONArray(required))
        }
        return JSONObject()
            .put("name", name)
            .put("description", description)
            .put("parameters", schema)
    }

    private fun isRotatableFailure(code: Int, message: String): Boolean {
        if (code == 429 || code == 403 || code == 401 || code == 503) return true
        val lower = message.lowercase()
        return lower.contains("resource_exhausted") ||
            lower.contains("quota") ||
            lower.contains("rate limit") ||
            lower.contains("exhausted") ||
            lower.contains("exceeded") ||
            lower.contains("429") ||
            lower.contains("api key")
    }

    private fun intProp(desc: String): JSONObject =
        JSONObject().put("type", "INTEGER").put("description", desc)

    private fun strProp(desc: String): JSONObject =
        JSONObject().put("type", "STRING").put("description", desc)
}
