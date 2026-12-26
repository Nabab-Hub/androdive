# Security Policy

## API Key & Data Privacy

- **Zero Backend:** Androdive streams screen frames and audio directly from your Android device to Google's Gemini Live API (`generativelanguage.googleapis.com`).
- **Local Storage:** Gemini API keys are stored locally in Android `SharedPreferences` on your device and are never transmitted anywhere other than Google's official API endpoint.
- **User Control:** You can pause AI execution or terminate the session at any time via the floating overlay pill or persistent notification.

## Reporting a Vulnerability

If you discover a security issue in Androdive, please avoid opening a public issue with exploit details. Contact the maintainers privately through GitHub Security Advisories (`https://github.com/Nabab-Hub/androdive/security/advisories`).
