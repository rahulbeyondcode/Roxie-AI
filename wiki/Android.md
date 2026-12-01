# Android assistant

**Current app:** [Roxie for Android](../roxie-android/README.md) is a native Kotlin and Jetpack Compose app. It opens to the voice orb. Recording and playback are real; the service responses are local samples. **Text chat** is a separate offline screen with scripted replies and simulated memory approvals.

**Long-term goal:** Replace Google Assistant **as far as standard Android allows**, including performing supported phone actions. [Transaction tracking](Transactions.md) is a core use case. The current preview does not implement assistant invocation or phone integrations.

## Voice preview

| Control | Behaviour |
| --- | --- |
| First use | Android asks for microphone permission. After granting from a tap, recording can start as the app resumes. If permission interrupted a hold, hold again to record. |
| Tap | Tap the orb to begin and tap it again to finish. **Cancel** discards the clip. |
| Hold | Hold the orb to record and release to finish. To discard, drag to the bottom bin labelled **Swipe to the bin to delete**. It stays neutral until armed, then turns red and shows **Release to delete**. Release while armed to discard. |
| Interruptions | Discard before finishing skips all three services and playback. A cancelled hold discards. Backgrounding cancels the current recording or voice job; Back discards a recording or cancels processing/playback. |

While recording, each waveform bar uses a different recent 10 ms slice of microphone audio. The slices are arranged out of time order, so peaks do not sweep across the icon. Two wavy outlines bend around the steady Roxie portrait. Louder sound increases their speed and movement, and they keep bending at the maximum input level. After two quiet slices, the bars and outlines ease to rest over 20 ms instead of waiting for all the old peaks to age out. Actual screen timing also depends on audio buffering and display refresh. A turn is limited to 90 seconds. An empty recording, a blank transcript, and service or playback failures have separate notices. If speech preparation or playback fails after the reply arrives, the text remains available on the voice screen.

## Voice service interfaces

[`VoiceAudio.kt`](../roxie-android/app/src/main/java/dev/roxie/chat/VoiceAudio.kt) captures mono, 16 kHz, 16-bit PCM with `AudioRecord` and encodes finished recordings as in-memory WAV (`audio/wav`). [`VoiceTurnServices.kt`](../roxie-android/app/src/main/java/dev/roxie/chat/VoiceTurnServices.kt) runs the following sequence:

| Step | Interface | Current preview |
| --- | --- | --- |
| Speech-to-text (STT) | `SpeechToText.transcribe(VoiceClip)` → transcript text | Accepts the WAV and returns a fixed sample; it does not recognise what was spoken. |
| AI reply | `VoiceReplyService.reply(transcript)` → reply text | Returns a scripted answer for the sample transcript. |
| Text-to-speech (TTS) | `TextToSpeech.synthesize(reply)` → encoded `VoiceClip` | Returns the bundled eSpeak NG recording that matches the answer. |
| Playback | `VoiceAudio.play(VoiceClip)` | `MediaPlayer` plays the returned audio once from memory. |

The voice screen reports the current step, then labels the fixed outputs **Sample transcript** (“Hello Roxie, this is a voice test.”) and **Sample reply** (“Got it. This is a scripted preview reply.”). Voice preview text is screen state; it does not append messages to Text chat, change a draft, or trigger an approval. The microphone WAV buffer is cleared after the STT call, including on failure or cancellation. The reply audio buffer is cleared when playback completes or the job ends. No microphone clip is written to disk.

[`MainActivity.kt`](../roxie-android/app/src/main/java/dev/roxie/chat/MainActivity.kt) supplies the three fake services. Real adapters can replace them without changing the gestures or the sequence. Their endpoints, authentication, request/response formats, timeout/retry behaviour, and provider data handling still need decisions and tests. The [build](../roxie-android/app/build.gradle.kts) still pins the earlier Vosk recogniser and checksums its small US English model; the current fake STT does not use it. See [implementation history](History-and-Roadmap.md#android-and-voice-milestones).

## Text chat

- **New chat** starts a separate conversation. **Chats** reopens saved messages, drafts, and pending approvals from app-private storage, including after reopening the app.
- Replies support Markdown formatting and web links, without loading remote images or executing HTML.
- Start a message with `Remember`, or reach the third, sixth, or a later multiple-of-three turn, to see a mock memory proposal. Sending pauses until you choose **Approve change** or **Decline**. A decision updates the chat, without writing actual memory.
- Long-press a message and choose **Undo from here** to remove it and everything after it. Undoing a decision reopens its approval. Use a chat's options in **Chats** to delete that conversation and its draft; deleting the last chat creates a fresh one.
- The app blocks screenshots and recent-app previews. See [installation and build instructions](../roxie-android/README.md#run-on-a-phone-or-emulator) and [verification evidence](Verification.md#android-and-voice-checks).

## Platform limits

Investigate [`ROLE_ASSISTANT`](https://developer.android.com/reference/android/app/role/RoleManager#ROLE_ASSISTANT), [`VoiceInteractionService`](https://developer.android.com/reference/android/service/voice/VoiceInteractionService) and assist activity options. Check role availability and user consent, then test which gesture, button or device entry points actually work on Rahul's target Android 15 phone. Do not promise wake-word, lock-screen or background microphone access before API and OEM testing.

| Capability | Approach to evaluate | Limit |
| --- | --- | --- |
| Open apps or take supported actions | Intents and public APIs; app-specific actions where available | Calls and SMS are not categorically impossible, but may require user interaction, a permission or a separate default-app role. Silent Wi-Fi/mobile-data toggles and protected settings are not general assistant powers. |
| Read notifications or SMS | User-granted [Notification Access](Transactions.md#capture-scope); SMS inbox access is a separate decision | Notification access is not an SMS inbox API and cannot guarantee complete capture. |
| Observe app usage or support focus | Usage Access (`PACKAGE_USAGE_STATS`); platform-dependent events | Not unrestricted monitoring or app control. An app-blocker example did not establish a Roxie requirement. |
| Automate UI or manage device policy | Accessibility with explicit enablement, or applicable managed-device APIs | Accessibility is sensitive, fragile and policy-restricted. Legacy Device Admin provides narrow policies such as lock, not general app control. Neither is an approved core dependency. |
| Run voice in the background | Assistant/audio APIs or eligible foreground service | Microphone access and background service starts are restricted; validate on the target device. |

Default-assistant selection does not confer OEM privileges. Root/Magisk, custom ROMs, privileged app installation, ADB-grantable special permissions and managed-device ownership were discussed, **not approved**. The target phone was reported to have a locked bootloader. A system partition path alone grants no blanket permissions; allowlists and applicable signing rules still matter. Do not assume a Play Store release or ask for broad SMS or Accessibility permissions without a new decision. Check the [Android platform docs](https://developer.android.com/) and then-current [Google Play permissions policy](https://support.google.com/googleplay/android-developer/answer/9888170) before implementing.

## Proposed first sequence

1. Test the preview on the target Android 15 phone. Replace the fake voice services once their contracts are available and exercise real audio, transcript, reply and cancellation paths. Design dedicated device credentials before broader deployment.
2. Validate default-assistant invocation and quick capture on Android 15. In-app tap and hold already have a preview; invocation from outside the app is separate.
3. Use synthetic, sanitised notification fixtures to validate [transaction capture and review](Transactions.md). Add authenticated, purpose-built sync only after deciding the data and consent boundaries.
4. Evaluate voice activity detection, notifications/reminders and supported phone actions in stages. Usage or accessibility integrations are optional later. Wake word, offline sync, exact release scope, supported devices and distribution remain open.
