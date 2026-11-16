# Verification

These are development checks, not a production or product acceptance sign-off. The earlier text-prototype repair used synthetic data. No call was made to the configured hosted model, and no personal database or credentials were used.

| Check | Observed result |
| --- | --- |
| Dependency installs (earlier repair) | Brain and the former web client passed `pnpm install --frozen-lockfile` in scratch directories with pnpm `10.30.2`. |
| Brain | Full semantic typecheck, ESLint and JavaScript build passed on the host. Plain Node loaded the compiled entry and reached configuration validation in an isolated directory without credentials. |
| Former web client (earlier repair) | ESLint and TypeScript/Vite production build passed before the Android migration. |
| HTTP fixtures | Owner-token rejection, session IDs and close, deterministic greeting, request validation, redacted provider error, decline, and repeat approval without another write passed in [`http.test.ts`](../roxie-brain/test/http.test.ts). |
| Agent and DB fixtures | [`db.test.ts`](../roxie-brain/test/db.test.ts) passed against disposable Postgres 16/pgvector with a fake model and embedding function. It covered migration repeatability, failed/concurrent seeding, onboarding enforcement, confirmation before writes, category resolution, semantic search, stale edit rejection and deletion. |
| Python embedder | Updated source ran in a cached dependency/model image with networking disabled. Health, real CPU inference, vector dimension and invalid/oversized request handling passed. This was not a fresh Docker image build. |
| Compose and Git ignore | `docker compose --env-file /dev/null config --quiet` passed with synthetic required values supplied through the environment. `git check-ignore` confirmed local root/Brain/web env files were ignored. Normal Docker bridge start was not available on the review host; the disposable Postgres fixture used host networking bound to loopback. |
| Wiki consolidation (24 Nov 2026) | Cross-checked product decisions against the three handoffs and current runtime claims against source. Checked page navigation, local links and heading anchors, external references, the working-tree inventory, the sample JSON and duplicate substantive paragraphs. Android references do not substitute for a device test. |

## Android migration checks

- Debug and unsigned release APKs built. Android lint reported no errors. APK inspection confirmed that only the debug variant allows HTTP to `127.0.0.1`.
- Eight Android JVM tests passed for the HTTP client, chat state and Markdown rendering. Brain lint, typecheck, build and both test suites passed, including the disposable pgvector fixture. Compose configuration also validated.
- The Android UI and USB connection have not been tested on a device or emulator. No hosted model call was made.

## Re-run before a release

Run `pnpm lint`, `pnpm typecheck`, `pnpm build` and `pnpm test` in Brain. The DB test skips without `ROXIE_TEST_DB_URL`, which must point to a **disposable empty local** pgvector database named `roxie_test` or `roxie_test_<suffix>`. In Android, run `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease`. [CI](../.github/workflows/verify.yml) defines these checks plus Python syntax and Compose validation.

Still verify fresh image builds and full Compose startup; on-device chat and assistive-technology flows; live model tool reliability and provider retention; migrated data from a representative backup; and backup/restore. Android assistant-role integration, transactions, reminders and voice are not implemented, so their scenario tables are targets, not test results.
