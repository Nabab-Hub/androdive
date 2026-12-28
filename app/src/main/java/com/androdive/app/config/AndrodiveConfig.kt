package com.androdive.app.config

import android.content.Context

/**
 * Persists user configuration for Androdive (multi-key pool with rotation,
 * frame rate, proactive video, and system instructions).
 */
class AndrodiveConfig(context: Context) {
    private val prefs = context.getSharedPreferences("androdive_prefs", Context.MODE_PRIVATE)

    var apiKeysRaw: String
        get() = prefs.getString(KEY_API_KEYS, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_API_KEYS, value).apply()
            val count = parseKeys(value).size
            if (count > 0 && currentKeyIndex >= count) {
                currentKeyIndex = 0
            }
        }

    val apiKeys: List<String>
        get() = parseKeys(apiKeysRaw)

    var currentKeyIndex: Int
        get() = prefs.getInt(KEY_CURRENT_INDEX, 0).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_CURRENT_INDEX, value.coerceAtLeast(0)).apply()

    /**
     * Returns the currently active Gemini API key, or null if none are configured.
     */
    fun activeApiKey(): String? {
        val keys = apiKeys
        if (keys.isEmpty()) return null
        return keys[currentKeyIndex.coerceIn(0, keys.lastIndex)]
    }

    /**
     * Advances to the next API key in the pool and returns it, or null if fewer than 2 keys exist.
     * Wraps around to index 0 after reaching the last key.
     */
    fun rotateToNextKey(): String? {
        val keys = apiKeys
        if (keys.size <= 1) return null
        val next = (currentKeyIndex + 1) % keys.size
        currentKeyIndex = next
        return keys[next]
    }

    var fps: Int
        get() = prefs.getInt(KEY_FPS, 1).coerceIn(1, 4)
        set(value) = prefs.edit().putInt(KEY_FPS, value.coerceIn(1, 4)).apply()

    var proactiveVideo: Boolean
        get() = prefs.getBoolean(KEY_PROACTIVE_VIDEO, true)
        set(value) = prefs.edit().putBoolean(KEY_PROACTIVE_VIDEO, value).apply()

    private fun parseKeys(raw: String): List<String> =
        raw.split('\n', ',', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    companion object {
        private const val KEY_API_KEYS = "gemini_api_key"
        private const val KEY_CURRENT_INDEX = "gemini_api_key_index"
        private const val KEY_FPS = "screen_fps"
        private const val KEY_PROACTIVE_VIDEO = "proactive_video"

        const val MODEL_NAME = "models/gemini-4-live"

        val DEFAULT_SYSTEM_INSTRUCTION = """
            You are Androdive, a real-time Android screen assistant modeled after Skydive.
            You receive a continuous live video feed of the user's Android screen and live voice/text input.

            COORDINATE SYSTEM:
            - All screen coordinates use a normalized 0..1000 grid:
              - x = 0 is the left edge, x = 1000 is the right edge.
              - y = 0 is the top edge, y = 1000 is the bottom edge.

            RULES FOR ACTING:
            - Speak concisely and naturally while acting.
            - Use `highlight_area` when pointing something out to the user or right before tapping.
            - Use `tap`, `long_press`, `swipe`, `type_text`, `press_back`, `press_home`, or `open_recents` to control the phone.
            - After performing an action, look at the updated screen frames before taking the next step.
            - If a sensitive action is requested (e.g., payments, deleting data, sending messages), confirm verbally with the user before executing.
            - If the user interrupts or tells you to stop, stop immediately.
        """.trimIndent()
    }
}
