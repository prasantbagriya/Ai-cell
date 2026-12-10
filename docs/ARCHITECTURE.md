# Architecture and engineering plan

## Product target

Moto G67 Power 5G, 8 GB RAM. The app is local-first: training examples and preferences should remain on-device. Device model, Android build, available storage, thermal limits, and installed offline language packs must be checked on the actual handset before choosing model sizes.

## Current modules

| Module | Current state | Notes |
|---|---|---|
| Android shell | Starter | Kotlin Activity, Android Views |
| SIM inventory | Prototype | Reads active subscriptions with runtime permission |
| SIM 2 call request | Not guaranteed | Telecom account IDs are OEM-specific; never assume subscription ID equals PhoneAccountHandle ID |
| Local training notes | Implemented | SharedPreferences; suitable only for small non-sensitive examples |
| Reply generation | Placeholder | Rule-based string, not a trained model |
| Offline speech input | Best-effort prototype | Uses createOnDeviceSpeechRecognizer on API 31+ only when reported available |
| Voice output | Basic platform TTS | Depends on installed Hindi voice and offline availability |
| Voice cloning | Not implemented | Requires an explicitly consented voice dataset and a compatible local synthesis model |
| Cellular call audio bridge | Not implemented | Standard third-party Android APIs do not provide universal two-way cellular call audio capture/injection |

## Proposed layered design

1. UI layer — call preparation, training examples, consent and AI disclosure.
2. Telephony adapter — inspect subscriptions and available PhoneAccountHandles; show uncertainty and let the user confirm the SIM in Android's system UI.
3. Conversation engine — interface-based abstraction so a small quantized on-device model can replace the rule-based stub.
4. Speech input — on-device recognizer only; fail closed if unavailable rather than silently sending audio to a cloud service.
5. Speech output — platform offline TTS initially; later an audited local TTS model.
6. Memory — explicit user-approved examples, local storage, delete/export controls, and encryption before storing sensitive content.

## Critical telephony boundary

Android Telecom supports call placement and call lifecycle integration, but it does not expose a general public API for an ordinary app to tap both sides of a carrier cellular call and inject arbitrary generated audio. InCallService is associated with the default dialer role and still does not imply unrestricted cellular call recording or injection. ConnectionService can implement a VoIP calling product, not convert the handset's physical SIM call into a programmable audio stream. Any future cellular audio work must be based on documented OEM/carrier support and tested on the target device.

## Milestones

- [x] Basic Android project and local examples
- [x] Best-effort SIM inventory
- [x] Explicit on-device speech recognition path
- [ ] Add Gradle wrapper and verify reproducible build on CI
- [ ] Add unit tests for memory and response policy
- [ ] Replace SharedPreferences with Room + encrypted storage if sensitive data is stored
- [ ] Integrate a compatible quantized on-device LLM after device benchmarking
- [ ] Evaluate offline Hindi STT/TTS on the exact phone
- [ ] Investigate documented OEM-supported call audio routing; otherwise use a VoIP architecture instead of physical SIM
- [ ] Add explicit AI disclosure and user confirmation before outbound calls

## Privacy and trust

The app must identify itself as an AI assistant to call recipients. Use only the owner's voice with their explicit consent for any future voice model. Do not collect, retain, or train on another person's voice or conversation without their informed consent.
