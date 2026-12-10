# AI Calling Room (Android prototype)

An experimental Android starter for a local-first calling assistant.

## Important limitation

This repository is **not** a fully autonomous cellular-call AI. Standard third-party Android apps cannot generally capture both sides of an ordinary SIM call and inject synthesized speech into that call. Android's public Telecom APIs can request a call and, on some devices, select a phone account/SIM, but they do not provide a general-purpose cellular audio bridge. This prototype therefore does not pretend to speak to a recipient autonomously.

## Current prototype scope

- Lists active SIM subscriptions when Android permissions and device support allow.
- Shows available call-capable phone accounts.
- Provides a guarded, best-effort SIM/account match for a user-initiated test call.
- Stores user-provided conversation examples locally in app preferences.
- Includes a simple local rule-based reply placeholder.
- Has an explicit Android on-device SpeechRecognizer path on API 31+ when the device reports it available; it fails closed instead of falling back to cloud speech.
- Uses Android TextToSpeech where an installed voice is available; offline availability depends on the installed voice package.

## Build

1. Open this repository in Android Studio (recent stable version).
2. Let Gradle sync.
3. Run on a physical Android device.
4. Grant phone and microphone permissions only if you want to test those features.

The starter uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, and Java 17.

## Safety and privacy

- Use only your own voice for any future voice-cloning feature, with explicit consent.
- Tell call recipients clearly when they are speaking with an AI assistant. Do not impersonate a person or mislead recipients.
- Obtain appropriate consent before recording or processing another person's conversation.
- Training examples are stored locally by this prototype; uninstalling the app or clearing its data removes them.

## Roadmap (not implemented)

- Replace the rule-based placeholder with a quantized on-device language model.
- Evaluate genuinely offline speech recognition and local TTS on the target phone.
- Investigate OEM/carrier-supported call-audio integration. Do not assume ordinary Android permissions can provide it.
- Add tests, encryption at rest, export/delete controls, and clear AI-disclosure flows.

## License

No license has been granted yet. All rights reserved unless the repository owner adds a license.

## CI

GitHub Actions runs a debug APK build on pushes and pull requests to `main`. Check the Actions tab for the build result. The repository does not yet include a Gradle wrapper; CI installs Gradle 8.9 directly.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for module status, constraints, and the implementation roadmap.
