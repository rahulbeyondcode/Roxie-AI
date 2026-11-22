# Roxie for Android

Roxie is a native Kotlin and Jetpack Compose chat client for a local Brain service. It runs on Android 9 (API 28) or later. To build from source, use JDK 17 and Android SDK Platform 36 with Build Tools 36.0.0.

## Run on a phone or emulator

1. To try live chat, run a compatible local Brain service on the development computer. Leave port 5000 bound to loopback. You can preview the app without Brain.
2. Connect a phone with USB debugging enabled, or start an emulator. Confirm it appears in `adb devices`.
3. From `roxie-android/`, build and install the app, then forward the device port to the computer:

   ```bash
   ./gradlew :app:installDebug
   adb reverse tcp:5000 tcp:5000
   ```

   Alternatively, open `roxie-android/` in Android Studio, run the `app` configuration, and run the same `adb reverse` command. If more than one device is connected, select the device in Android Studio or use `adb -s <serial>` and `ANDROID_SERIAL` in the terminal.

4. Open **Roxie**. It opens directly to chat and tries `http://127.0.0.1:5000`. You can write a draft and retry the connection while Brain is offline.

To build without a device, run `./gradlew :app:assembleDebug`. The APK is `app/build/outputs/apk/debug/app-debug.apk`. To check the app, run `./gradlew :app:lintDebug :app:testDebugUnitTest`.

## Connection and privacy

- The app allows HTTP only to `127.0.0.1`, sends no owner token, and never follows HTTP redirects to another address. Live chat requires a backend that accepts local app connections.
- Chat and draft are held in memory and survive screen rotation. New chat resets both and attempts to close the previous session. Process death clears local chat state. Screenshots and recent-app previews are disabled.
- Memory changes require **Approve change** or **Decline**. Typing a reply does not approve a change. Voice, notification access and Android assistant-role integration are not included.
