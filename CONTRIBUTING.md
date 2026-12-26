# Contributing to Androdive

Thank you for your interest in contributing to **Androdive**!

## Development Setup

### Android App
- Android Studio Ladybug+ or JDK 17 + Android SDK 35
- Build locally with `./gradlew assembleDebug`

### Landing Page (`web/`)
- Node.js 20+
- `cd web && npm install && npm run dev`

## Pull Request Process
1. Fork the repository and create a feature branch (`git checkout -b feat/my-feature`).
2. Follow Conventional Commits (`feat:`, `fix:`, `docs:`, `chore:`).
3. Ensure `./gradlew assembleDebug` and `cd web && npm run build` pass before submitting.
4. Open a Pull Request describing the change and any device testing performed.
