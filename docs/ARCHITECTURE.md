# Androdive Architecture

## Overview

Androdive runs a foreground service (`AndrodiveSessionService`) that bridges four Android system subsystems with the Gemini Live WebSocket API (`BidiGenerateContent` on `v1beta`):

```
┌─────────────────────────────────────────────────────────────┐
│                   AndrodiveSessionService                   │
│                                                             │
│  ScreenStreamer (MediaProjection -> 720p JPEG @ 1-3 FPS)    │
│        │                                                    │
│        ▼                                                    │
│  GeminiLiveClient (OkHttp WebSocket -> models/gemini-4-live)│
│        ▲                                 │                  │
│        │                                 ▼                  │
│  AudioEngine (16kHz PCM in / 24kHz out)  ToolCall Executor  │
│                                          │                  │
│                    ┌─────────────────────┴───────────────┐  │
│                    ▼                                     ▼  │
│         OverlayManager                    AndrodiveA11ySvc  │
│   (Pill + Tap/Highlight Rings)         (Tap, Swipe, Type)   │
└─────────────────────────────────────────────────────────────┘
```

## Key Components

| Component | File | Responsibility |
| :--- | :--- | :--- |
| Config & Key Pool | `config/AndrodiveConfig.kt` | Stores multi-line API keys, active key index, FPS, and proactive video setting. |
| Live WebSocket Client | `live/GeminiLiveClient.kt` | Manages `setup`, `realtimeInput` (`audio`, `video`, `text`), `toolCall`, `toolResponse`, and quota detection. |
| Screen Streamer | `capture/ScreenStreamer.kt` | Uses `MediaProjection` + `ImageReader` + `VirtualDisplay` to emit throttled JPEG frames. |
| Audio Engine | `audio/AudioEngine.kt` | `AudioRecord` (16 kHz mono PCM + AEC) and `AudioTrack` (24 kHz mono PCM) with instant `clearPlayback()` on `interrupted`. |
| Overlay Manager | `overlay/OverlayManager.kt` | Draggable floating control pill and non-touchable `Canvas` annotation overlay. |
| Accessibility Service | `accessibility/AndrodiveAccessibilityService.kt` | Maps normalized `0..1000` coordinates to screen pixels and dispatches gestures / text actions. |

## Multi-Key Auto-Rotation

1. `AndrodiveConfig` parses newline/comma/semicolon-separated Gemini API keys into a distinct list.
2. `GeminiLiveClient` monitors HTTP failure codes (`429`, `403`, `401`, `503`), WebSocket close codes (`1008`, `1011`, `1013`), and server `error` payloads for quota/resource exhaustion.
3. On exhaustion, `AndrodiveSessionService.onQuotaExhausted()` calls `config.rotateToNextKey()`, closes the exhausted WebSocket, and immediately opens a new `GeminiLiveClient` connection while keeping `ScreenStreamer` and `AudioEngine` running.

## WebSocket Message Lifecycle

1. **Setup**: Client sends `setup` with `model: "models/gemini-4-live"`, `responseModalities: ["AUDIO"]`, `systemInstruction`, `tools`, and optional `proactivity.proactiveVideo`.
2. **Setup Complete**: Server replies with `setupComplete`; client starts `AudioEngine` and `ScreenStreamer`.
3. **Realtime Input**: Client streams `realtimeInput.audio` (`audio/pcm;rate=16000`), `realtimeInput.video` (`image/jpeg`), and `realtimeInput.text`.
4. **Server Content & Tool Calls**: Server streams `serverContent.modelTurn.parts` (24kHz PCM audio), transcripts, `interrupted` signals, and `toolCall.functionCalls` answered via `toolResponse.functionResponses`.

## Normalized Coordinate System

All UI actions (`tap`, `long_press`, `swipe`, `highlight_area`) use a resolution-independent `0..1000` grid:
- `x = 0` is the left edge; `x = 1000` is the right edge.
- `y = 0` is the top edge; `y = 1000` is the bottom edge.

`AndrodiveAccessibilityService` converts normalized coordinates into device pixels using `resources.displayMetrics` at dispatch time.

## Audio Streaming & Barge-In

- **Input:** `AudioRecord` captures 16 kHz, 16-bit mono PCM (`audio/pcm;rate=16000`) using `VOICE_COMMUNICATION` with hardware `AcousticEchoCanceler` when available.
- **Output:** `AudioTrack` plays 24 kHz, 16-bit mono PCM responses on `USAGE_ASSISTANT`.
- **Barge-In:** When Gemini Live emits `serverContent.interrupted = true`, `AudioEngine.clearPlayback()` flushes the playback queue immediately.

## Permissions & Foreground Service

- `FOREGROUND_SERVICE_MEDIA_PROJECTION` and `FOREGROUND_SERVICE_MICROPHONE` keep screen capture and voice active across apps.
- `SYSTEM_ALERT_WINDOW` powers the draggable control pill and non-touchable annotation canvas.
- `BIND_ACCESSIBILITY_SERVICE` enables gesture dispatch and focused text input.
