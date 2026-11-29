# Local operations

The current Android preview runs offline. The standalone embedder is separate. The old Brain and web client are absent from `master`.

## Run locally

Use JDK 17, Android SDK Platform 36 and Build Tools 36.0.0. The app supports Android 9 (API 28) and later. Follow the [Android install guide](../roxie-android/README.md#run-on-a-phone-or-emulator). Build `:app:assembleDebug` from `roxie-android/` to produce `app/build/outputs/apk/debug/app-debug.apk`. A fresh build needs access to the Gradle dependencies and bundled Vosk model; once cached, the build checks can run with `--offline`. The installed preview needs no token, Brain server, or `adb reverse`.

Waydroid is the verified preview on the development PC. Its local preview launcher builds, installs and opens the debug APK; its setup and troubleshooting are kept in machine-local notes. The SDK emulator was not used for the November voice checks. See [verification](Verification.md#android-and-voice-checks) for what was actually tested.

## Legacy Compose

[Compose](../docker-compose.yml) and the [env template](../.env.docker.example) were retained when the old Brain was retired. The root file still references `./roxie-brain`, which is absent. `docker compose ... config --quiet` only validates the configuration; full `up --build` is not a working setup for the current checkout. Running Android does not require Compose.

| Where | Keys |
| --- | --- |
| Root Compose env | The retained file requires `DB_PASSWORD`, `BRAIN_OWNER_TOKEN` and `OPENROUTER_API_KEY`. `OPENROUTER_BASE_URL` defaults to `https://openrouter.ai/api/v1`. CI uses synthetic values for validation. |
| Retired backend topology | Brain used `127.0.0.1:5000` on the host; Postgres and the embedder stayed internal. Brain waited for service health checks, mounted its source for TSX watch, and disabled tracing through Compose. |
| Retired development setup | The old JavaScript services used Node `22.22.0` and pnpm `10.30.2` via Corepack. The earlier Android build used USB forwarding for loopback testing. These steps are not needed for the current app. |

Use existing local env files without overwriting them. The [ignore rules](../.gitignore) exclude env files except templates. Never paste resolved credentials into logs or tickets. For a retained Postgres volume, changing an env value does not change an initialised role's password.

## Embedder

[`main.py`](../roxie-embedder/main.py) loads pinned `BAAI/bge-large-en-v1.5` weights on CPU and probes inference before accepting requests. Docker pins CPU PyTorch, prefetches the revision and enables offline mode at runtime. The native requirements file includes GPU dependencies; for a CPU setup follow the [Docker dependency configuration](../roxie-embedder/Dockerfile) in an isolated Python 3.11 environment. From `roxie-embedder/`, run `python -m uvicorn main:app --host 127.0.0.1 --port 5001`.

`GET /health` reports successful startup. `POST /embed` requires JSON `{"text":"..."}` with one nonblank field up to 2,000 characters and a bounded body. It returns an array of 1,024 finite values as `embedding`. Invalid inputs return validation errors; contention returns `503`. Inference runs off the event loop with one request at a time. The retired Brain validated the result and used an HTTP timeout. Changing embedding models requires a coordinated migration and re-embedding plan; legacy rows may lack source summaries.

## Troubleshooting and backups

- **No microphone capture:** check Android's microphone permission and the device or Waydroid input. With the current fakes, a sample transcript is not evidence of transcription accuracy. See [voice controls](Android.md#voice-preview).
- **Build fails:** confirm the SDK/JDK versions and dependency or model availability. CI initialises the Android SDK before invoking Gradle; see [verification](Verification.md#repository-and-ci-checks).
- **Before a future schema change:** take a protected Postgres backup. For an already-running compatible Compose database, a manual dump with restrictive shell permissions (`umask 077`) is `docker compose --env-file .env.docker exec -T postgres pg_dump -U roxie_user -d roxie -Fc > roxie-backup.dump`. Store it outside the repo and validate restores only in a disposable database. No restore drill or scheduled backup was verified.

## Git checkout

The normal project folder is the only active worktree after the [master reconciliation](History-and-Roadmap.md#november-commit-reconstruction-and-master-sync). `git status --short --branch` shows the local branch and its tracking reference; `git log origin/master` shows the fetched GitHub history. `git rev-list --left-right --count master...origin/master` reports `0 0` when neither side has missing commits. `git worktree list` shows any linked worktrees.
