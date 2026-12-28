<p align="center">
  <img src="docs/assets/logo.png" alt="Androdive Logo" width="140" />
</p>

<h1 align="center">Androdive</h1>

<p align="center">
  <strong>Open-source, real-time AI screen &amp; voice agent for Android — inspired by OpenAI Skydive, powered by Gemini 4 Live.</strong>
</p>

<p align="center">
  <a href="https://nabab-hub.github.io/androdive/"><img src="https://img.shields.io/badge/Website-Live%20Site-6EA8FE?style=for-the-badge" alt="Website" /></a>
  <a href="https://github.com/Nabab-Hub/androdive/releases"><img src="https://img.shields.io/github/v/release/Nabab-Hub/androdive?include_prereleases&style=for-the-badge&color=6EA8FE" alt="Release" /></a>
  <a href="https://github.com/Nabab-Hub/androdive/actions/workflows/release.yml"><img src="https://img.shields.io/github/actions/workflow/status/Nabab-Hub/androdive/release.yml?style=for-the-badge&label=Build" alt="Build Status" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-5CE0A0?style=for-the-badge" alt="License: MIT" /></a>
  <img src="https://img.shields.io/badge/Android-10%2B%20(API%2029%2B)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 10+" />
</p>

---

**Androdive** streams a continuous live video feed of your Android screen alongside bidirectional 16 kHz / 24 kHz PCM voice over the **Gemini Live API** (`models/gemini-4-live`), letting the AI see what is on your phone, speak naturally with instant barge-in, highlight UI elements with on-screen overlays, and execute taps, swipes, typing, and navigation via Android's `AccessibilityService`.

## Contents

- [Features](#features)
- [Quick Start](#quick-start)
- [Supported AI Tools](#supported-ai-tools)
- [Multi-Key Rotation](#multi-key-rotation)
- [Architecture](#architecture)
- [Building from Source](#building-from-source)
- [Troubleshooting](#troubleshooting)
- [Privacy & Safety](#privacy--safety)

## Features

- **Real-Time Screen Streaming (`MediaProjection`)**: Continuously captures and downscales your display to 720p JPEG frames (1–3 FPS configurable) with zero screenshot-loop lag.
- **Bidirectional Live Voice (`AudioRecord` + `AudioTrack`)**: Streams 16 kHz mono PCM mic audio with hardware `AcousticEchoCanceler` and plays 24 kHz PCM voice responses with instant interruption (`barge-in`).
- **Skydive-Style Visual Overlays (`WindowManager`)**:
  - **Floating Control Pill**: Draggable overlay with live status, Mic mute/unmute, **Pause/Resume** (instant user takeover), and **Stop (`✕`)**.
  - **Non-Touchable Annotation Layer**: Draws pulsing tap rings and labeled highlights directly over apps.
- **Full Android UI Control (`AccessibilityService`)**: Executes `tap`, `long_press`, `swipe`, `type_text`, `highlight_area`, `press_back`, `press_home`, and `open_recents` using a resolution-independent `0..1000` coordinate grid.
- **Automatic Multi-Key Gemini API Rotation**: Paste multiple Gemini API keys (one per line). If any key hits `429` / `RESOURCE_EXHAUSTED` / quota limits, Androdive automatically rotates to the next key and reconnects seamlessly without dropping your screen or audio session.
- **Proactive Video**: Optionally lets Gemini proactively speak or point things out when your screen changes.

## Quick Start

### 1. Download & Install
Download the latest APK from the [**Releases**](https://github.com/Nabab-Hub/androdive/releases) page and install it on an **Android 10+ (API 29+)** device.

### 2. Grant Permissions
Open **Androdive** and enable the required permissions from the home checklist:
1. **Microphone** — for live voice interaction.
2. **Display Over Other Apps** — for the floating control pill and visual highlights.
3. **Accessibility Service** (*Androdive Screen Control*) — for executing taps, swipes, and typing.
4. **Notifications** *(Android 13+)* — for the active foreground session indicator.

### 3. Add Gemini API Key(s)
Paste one or more Gemini API keys from [Google AI Studio](https://aistudio.google.com/) (one per line to enable automatic quota rotation), choose your frame rate, and tap **Start Androdive**.

## Supported AI Tools

| Tool | Description |
| :--- | :--- |
| `tap(x, y)` | Tap at normalized `0..1000` screen coordinates |
| `long_press(x, y, duration_ms)` | Long-press an element |
| `swipe(start_x, start_y, end_x, end_y)` | Scroll or swipe across the screen |
| `type_text(text)` | Enter text into the currently focused input field |
| `highlight_area(x, y, label)` | Draw a visual highlight ring and label over the screen |
| `press_back` / `press_home` / `open_recents` | Global Android navigation actions |

## Multi-Key Rotation

Paste multiple Gemini API keys (one per line, or separated by commas/semicolons) in the configuration field. Whenever the active key receives a `429`, `403`, `401`, `503`, or `RESOURCE_EXHAUSTED` response, Androdive automatically rotates to the next key and reconnects the WebSocket without dropping your screen or audio session.

## Architecture

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the full system diagram, WebSocket protocol details, coordinate mapping, and key-rotation lifecycle.

## Building from Source

```bash
git clone https://github.com/Nabab-Hub/androdive.git
cd androdive
./gradlew assembleDebug
```

The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Troubleshooting

- **Play Protect blocks sideloading:** Open **Play Store → Profile → Play Protect → Settings** and temporarily disable *Scan apps with Play Protect* while installing, or install via ADB (`adb install -r androdive.apk`).
- **Accessibility Service restricted (Android 13+ / Realme UI / ColorOS):** Go to **Settings → Apps → Androdive → ⋮ (top right) → Allow restricted settings**, then enable *Androdive Screen Control* under Accessibility.

## Privacy & Safety

- Screen frames and audio are streamed directly from your device to Google's Gemini Live API using your own API key(s) — Androdive has no intermediate backend server.
- You can pause AI control or terminate the session at any moment from the floating overlay pill or the persistent notification.

## License

MIT License — see [LICENSE](LICENSE). Contributions are welcome via [CONTRIBUTING.md](CONTRIBUTING.md)!
