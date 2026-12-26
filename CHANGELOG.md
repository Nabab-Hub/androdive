# Changelog

All notable changes to **Androdive** are documented in this file.

## [1.0.2] - 2026-12-21
### Fixed
- Enabled v1, v2, and v3 APK signing schemes for `assembleRelease` to improve device compatibility.
- Updated GitHub Actions release workflow to publish `androdive.apk` from `assembleRelease`.

## [1.0.1] - 2026-12-21
### Added
- Custom Androdive launcher icons (`mipmap-mdpi` through `xxxhdpi`) and in-app header logo.
- Lowered `minSdk` from 29 to 26 (Android 8.0+).

## [1.0.0] - 2026-12-21
### Added
- Initial release of Androdive powered by Gemini 4 Live (`BidiGenerateContent` over WebSockets).
- Continuous `MediaProjection` screen streaming and bidirectional 16kHz/24kHz PCM voice.
- `AccessibilityService` gesture execution and `WindowManager` floating overlay pill + tap rings.
- Automatic multi-key Gemini API rotation on quota exhaustion.
