# Repository inventory

Map of current project files. The wiki is indexed by its own [home page](README.md). Local credentials, installed dependencies, generated builds, editor settings and Git internals are not project source.

## Root and CI

- [Compose](../docker-compose.yml) and its [env template](../.env.docker.example) preserve the legacy setup; they do not run the full backend on current `master`. [Ignore rules](../.gitignore) keep local env files and builds out of Git.
- [Verification workflow](../.github/workflows/verify.yml): Android SDK setup, lint, unit tests, debug and release builds, Python syntax and Compose configuration validation.

## Retired source

- `roxie-web-chat/` was replaced by Android. Its [earlier published source](https://github.com/rahulbeyondcode/Roxie-AI/tree/4cd1a0f8571b2cc08364da05a2027f4e9f340259/roxie-web-chat) remains in Git history.
- `roxie-brain/` was retired and backed up privately. [Brain and memory](Brain.md) describes the last local version and links the earlier published source. The legacy Compose file still refers to it; current CI does not build it.

## Embedder

- [FastAPI service](../roxie-embedder/main.py), [Dockerfile](../roxie-embedder/Dockerfile) and [Docker ignore](../roxie-embedder/.dockerignore).
- [Native requirements](../roxie-embedder/requirements.txt) and [Docker requirements](../roxie-embedder/requirements-docker.txt): the latter is paired with separately installed CPU torch.

## Android

| Area | Files |
| --- | --- |
| Build and setup | [Install guide](../roxie-android/README.md), [Gradle settings](../roxie-android/settings.gradle.kts), [app build](../roxie-android/app/build.gradle.kts), [manifest](../roxie-android/app/src/main/AndroidManifest.xml) |
| UI | [Activity and voice adapter injection](../roxie-android/app/src/main/java/dev/roxie/chat/MainActivity.kt), [theme](../roxie-android/app/src/main/java/dev/roxie/chat/RoxieTheme.kt), [voice orb and gestures](../roxie-android/app/src/main/java/dev/roxie/chat/VoiceScreen.kt), [navigation, conversation and approvals](../roxie-android/app/src/main/java/dev/roxie/chat/ChatScreen.kt), [Markdown](../roxie-android/app/src/main/java/dev/roxie/chat/ChatMarkdown.kt) |
| Voice | [Capture, WAV and playback](../roxie-android/app/src/main/java/dev/roxie/chat/VoiceAudio.kt), [service interfaces and fakes](../roxie-android/app/src/main/java/dev/roxie/chat/VoiceTurnServices.kt), [bundled reply audio](../roxie-android/app/src/main/res/raw), [model licence](../roxie-android/app/src/main/assets/voice-LICENSE.txt) |
| Chat and retained client | [Chat state and mock approvals](../roxie-android/app/src/main/java/dev/roxie/chat/ChatViewModel.kt), [app-private chat persistence](../roxie-android/app/src/main/java/dev/roxie/chat/ChatStore.kt), [retained Brain HTTP client](../roxie-android/app/src/main/java/dev/roxie/chat/BrainApi.kt) |
| Tests | [Voice service sequence and cleanup](../roxie-android/app/src/test/java/dev/roxie/chat/VoiceTurnServicesTest.kt), [chat state](../roxie-android/app/src/test/java/dev/roxie/chat/ChatViewModelTest.kt), [Markdown safety](../roxie-android/app/src/test/java/dev/roxie/chat/ChatMarkdownTest.kt), [retained HTTP client fixtures](../roxie-android/app/src/test/java/dev/roxie/chat/BrainApiTest.kt) |
