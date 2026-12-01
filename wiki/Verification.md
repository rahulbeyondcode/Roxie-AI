# Verification

These are development checks, not a production or product acceptance sign-off. No live provider or new Brain was tested. The earlier backend fixtures used synthetic data and a disposable database, without personal credentials.

## Earlier text prototype and Android migration

| Check | Observed result |
| --- | --- |
| Dependency installs (earlier repair) | Brain and the former web client passed `pnpm install --frozen-lockfile` in scratch directories with pnpm `10.30.2`. |
| Retired Brain | Full semantic typecheck, ESLint and JavaScript build passed on the host. Plain Node loaded the compiled entry and reached configuration validation in an isolated directory without credentials. |
| Former web client (earlier repair) | ESLint and TypeScript/Vite production build passed before the Android migration. |
| Retired HTTP fixtures | `http.test.ts` passed owner-token rejection, session IDs and close, deterministic greeting, request validation, a redacted provider error, decline, and repeat approval without another write. |
| Retired agent and DB fixtures | `db.test.ts` passed against disposable Postgres 16/pgvector with a fake model and embedding function. It covered migration repeatability, failed/concurrent seeding, onboarding enforcement, confirmation before writes, category resolution, semantic search, stale edit rejection and deletion. |
| Python embedder | Updated source ran in a cached dependency/model image with networking disabled. Health, real CPU inference, vector dimension and invalid/oversized request handling passed. This was not a fresh Docker image build. |
| Compose and Git ignore | `docker compose --env-file /dev/null config --quiet` passed with synthetic required values supplied through the environment. `git check-ignore` confirmed local root/Brain/web env files were ignored. Normal Docker bridge start was not available on the review host; the disposable Postgres fixture used host networking bound to loopback. |
| Wiki consolidation (24 Nov 2026) | Cross-checked product decisions against the three handoffs and current runtime claims against source. Checked page navigation, local links and heading anchors, external references, the working-tree inventory, the sample JSON and duplicate substantive paragraphs. Android references do not substitute for a device test. |
| Native Android migration (25 Nov 2026) | Debug and unsigned release APKs built with no lint errors; eight JVM tests passed. APK inspection confirmed that only the earlier client's debug variant allowed HTTP to `127.0.0.1`. This build was not tested on a device or emulator and made no hosted model call. Later Waydroid results below are for the offline app. |

## Android and voice checks

| Stage | Observed result |
| --- | --- |
| Offline chat and visual voice preview | Waydroid ran the Android build. Checks covered navigation between voice and text, saved-chat deletion, tap/hold transitions and the bottom bin's neutral/armed/discard states. |
| Microphone path | Waydroid exposed an input stream. A short recording captured sample speech routed through that input. Android showed the first-use microphone permission prompt. The image had no system STT or TTS service. |
| Vosk and scripted speech prototype | Tap and hold both saved recognised text in the active chat and produced the expected bundled reply audio. A spoken mock proposal could be declined in Text chat. Tap Cancel, the red bin, gesture cancellation and backgrounding stopped capture without adding a message. Recognition was checked with sample audio, not benchmarked for arbitrary speech or accents. |
| Direct clip playback | In Waydroid, output matched the sample audio sent to the microphone for both tap and hold. Cancel, the armed bin and gesture cancellation discarded the clip; backgrounding released the active player and playback did not resume. Text chat stayed unchanged. The owner separately reported that live recording and playback worked. |
| Current fake voice API preview | In Waydroid, both tap and hold displayed the sample transcript and reply and played the expected reply audio. **Cancel** and red-bin release stopped recording, displayed no sample transcript and created no speech player. Text chat was unchanged. This checks the sequence and playback, not speech accuracy or real endpoint behaviour. |
| Microphone-driven pulse (1 Dec 2026) | Routed silence, a quiet tone and a loud tone through Waydroid's microphone. In both tap and hold modes, the on-screen waveform measured 4, 22 and 41 pixels high and returned to 4 pixels after the sound stopped. Tap Cancel and the armed red bin still discarded the recording. |
| Independent bars and wavy outlines (1 Dec 2026) | Routed a series of short, varied sound bursts through Waydroid. Measured different bar heights within the same frame and three changing contours in both recording modes. The portrait stayed fixed, and the display returned to its silent state. Tap Cancel and the red bin still worked. |
| Non-directional bars and stronger orb motion (1 Dec 2026) | In both recording modes, isolated sound bursts moved the highest bar between non-adjacent positions in both directions. The orb uses two animated outlines. Frame comparisons showed more movement with loud input than quiet input, and 28 distinct outline frames out of 28 during a sustained near-full-scale tone. Both modes settled in silence and still discarded correctly. |
| Faster settling (1 Dec 2026) | Used tones with quiet gaps in Waydroid. In tap and hold modes, the visible fade took approximately 15–25 ms where an intermediate frame was captured. From silence at the host audio monitor to the first fully settled frame took 104–133 ms, including audio and display latency. Both discard gestures still worked. |
| Android unit tests and builds | The voice API preview passed 15 JVM tests: three retained HTTP client tests, one Markdown test, seven chat state tests and four voice service tests. The voice tests check service order and data hand-off, blank transcription, cancellation during STT, and cleanup with reply text retained after playback failure. Lint reported no errors; debug and unsigned release APKs assembled. With the updated microphone animation, lint and the debug build passed with 19 tests, including checks for quiet-gap clearing, gaps interrupted by sound, input levels and clipping. |

Waydroid was used for the voice milestones. The final fake pipeline was tested with routed fixture audio. The owner’s live microphone confirmation applies to direct playback. The target Android 15 phone, real speech services, TalkBack and system assistant invocation were not verified here.

## Repository and CI checks

| Check | Observed result |
| --- | --- |
| November history | `git log` on the fetched `origin/master` showed 19 non-empty reconstructed commits with one author date per day from 12–30 November 2026 (`+05:30`). GitHub's comparison API also reported 19 commits. [History](History-and-Roadmap.md#november-commit-reconstruction-and-master-sync) explains the difference between author dates and work evidence. |
| Original checkout recovery | A private pre-sync backup preserved files, the index and merge metadata. `ce2c54b` retained both parents and had no source-tree diff against `bfa1731`. `git ls-remote` matched local and tracking `master`; divergence was `0 0`, the index had no conflicts, the working tree was clean, and `git worktree list` showed one worktree. `git push --dry-run` reported `Everything up-to-date`. |
| Local verification of the published tree | Android lint, all 15 tests and both APK builds passed in an isolated checkout. The first combined build attempt reached the tests but exceeded its command timeout; the rerun completed. Python syntax and Compose validation with synthetic settings also passed. |
| First GitHub Actions push | [Run `46302990997`](https://github.com/rahulbeyondcode/Roxie-AI/actions/runs/46302990997) failed before Gradle because `sdkmanager` was not on the runner's path. Configuration checks passed. |
| Android SDK setup and reconciled `master` | `bfa1731` set up the Android SDK before invoking Gradle. [Run `46303139988`](https://github.com/rahulbeyondcode/Roxie-AI/actions/runs/46303139988) then passed. [Run `46304012225`](https://github.com/rahulbeyondcode/Roxie-AI/actions/runs/46304012225) on `ce2c54b` also passed Android lint, unit tests, both APK builds, Python syntax and Compose configuration validation. |

## Re-run before a release

From `roxie-android/`, run `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease`. Use `--offline` when the build dependencies and model are already cached. [CI](../.github/workflows/verify.yml) runs the same Android tasks plus Python syntax and Compose configuration validation. There is no Brain job while its source is retired.

Still verify the target phone and accessibility flows; real STT, AI and TTS adapters with cancellation and failure cases; and data handling before live provider use. Verify a fresh backend stack, migrated data and backup/restore only after a replacement backend is defined. System assistant invocation, speaker identification, transactions and reminders remain unimplemented.
