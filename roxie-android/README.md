# Roxie for Android

Roxie is a native Kotlin and Jetpack Compose chat prototype. It runs on Android 9 (API 28) or later. To build from source, use JDK 17 and Android SDK Platform 36 with Build Tools 36.0.0.

## Run on a phone or emulator

1. Connect a phone with USB debugging enabled, or start an emulator. Confirm it appears in `adb devices`.
2. From `roxie-android/`, build and install the app:

   ```bash
   ./gradlew :app:installDebug
   ```

   Alternatively, open `roxie-android/` in Android Studio and run the `app` configuration. If more than one device is connected, select the device in Android Studio or set `ANDROID_SERIAL` in the terminal.

3. Open **Roxie** and grant microphone access on first use. Tap the circle to start a turn and tap again to finish, or choose **Cancel** to discard. You can also hold the circle and release to finish, or swipe down to the bin and release when it turns red to discard.
4. Roxie plays the finished recording back once and clears it when playback ends. The clip stays in memory: no audio file, transcript, or chat message is created. Choose **Text chat** to read the conversation, continue typing, or review a pending change.

To build without a device, run `./gradlew :app:assembleDebug`. The APK is `app/build/outputs/apk/debug/app-debug.apk`. The first build still downloads and bundles the [Vosk small US English model](https://alphacephei.com/vosk/models) (about 40 MB, Apache 2.0). The model and eSpeak NG reply audio are kept for when voice chat resumes. To check the app, run `./gradlew :app:lintDebug :app:testDebugUnitTest`.

## Chat preview

- **New chat** starts a separate conversation. **Chats** lets you reopen a conversation with its messages, draft, and pending approval intact. Preview data is stored as JSON in app-private storage.
- Start a message with `Remember` to see a mock approval. Every third message in a chat also triggers one. Sending pauses until you choose **Approve change** or **Decline**.
- Long-press any message and choose **Undo from here** to remove it and everything after it in that chat. Undoing a decision reopens the approval.
- The preview does not contact a server or make real memory changes. Screenshots and recent-app previews are disabled.
