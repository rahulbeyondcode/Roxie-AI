# Roxie for Android

Roxie is a native Kotlin and Jetpack Compose chat client for the existing Brain service. It runs on Android 9 (API 28) or later. To build from source, use JDK 17 and Android SDK Platform 36 with Build Tools 36.0.0.

## Run on a phone or emulator

1. Follow [local setup](../wiki/Operations.md#run-locally) to start Brain on the development computer. Leave port 5000 bound to loopback.
2. Connect a phone with USB debugging enabled, or start an emulator. Confirm it appears in `adb devices`.
3. From `roxie-android/`, build and install the app, then forward the device port to the computer:

   ```bash
   ./gradlew :app:installDebug
   adb reverse tcp:5000 tcp:5000
   ```

   Alternatively, open `roxie-android/` in Android Studio, run the `app` configuration, and run the same `adb reverse` command. If more than one device is connected, select the device in Android Studio or use `adb -s <serial>` and `ANDROID_SERIAL` in the terminal.

4. Open **Roxie**, leave the server address at `http://127.0.0.1:5000`, and enter the `BRAIN_OWNER_TOKEN` configured on the backend. Start a chat.

To build without a device, run `./gradlew :app:assembleDebug`. The APK is `app/build/outputs/apk/debug/app-debug.apk`. To check the app, run `./gradlew :app:lintDebug :app:testDebugUnitTest`.

## Connection and privacy

- Release builds accept **HTTPS only**, using a certificate trusted by Android. Debug builds also accept HTTP to `127.0.0.1` for local testing with ADB reverse. Do not publish Brain to the LAN to bypass this setup.
- Use a server origin such as `https://roxie.example`, with no `/api` path. The app never follows HTTP redirects with your token.
- The token, chat and draft are held in memory, not written to disk. An active chat survives screen rotation; sign-out or process death clears it. Screenshots and recent-app previews are disabled. A signed-out session is closed on a best-effort basis, and Brain expires abandoned sessions.
- Memory changes require **Approve change** or **Decline**. Typing a reply does not approve a change. Voice, notification access and Android assistant-role integration are not included.
