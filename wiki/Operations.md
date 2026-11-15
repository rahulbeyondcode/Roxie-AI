# Local operations

Use Node 22 (the container and CI use `22.22.0`), pnpm `10.30.2` via Corepack, and Docker Compose. Do not install with npm or Yarn. Each JS service has its own lockfile and allows the `esbuild` build script explicitly. The setup is for local development, not an internet-facing deployment.

## Run locally

1. Create `.env.docker` from [the example](../.env.docker.example) **only if it does not already exist**. Set `DB_PASSWORD`, `BRAIN_OWNER_TOKEN` and `OPENROUTER_API_KEY`. Use a random owner token, for example from `openssl rand -hex 32`; Brain accepts 32–128 URL-safe alphanumeric, `_` or `-` characters. Keep it out of build settings, source, screenshots and logs. For an existing database volume, use its actual DB password; changing an env value does not change an initialised Postgres role.
2. Validate the configuration without printing resolved values, then start the backend:

   ```bash
   docker compose --env-file .env.docker config --quiet
   docker compose --env-file .env.docker up --build
   ```

3. [Install the Android debug app](../roxie-android/README.md#run-on-a-phone-or-emulator) and run `adb reverse tcp:5000 tcp:5000`. In Roxie, use `http://127.0.0.1:5000` and enter the owner token from `.env.docker`.

[Compose](../docker-compose.yml) publishes Brain on `127.0.0.1:5000` only. PostgreSQL and the embedder are internal. Brain waits for both health checks, runs with TSX watch and mounts its source for reload. Do not expose these services on a LAN or the internet as a shortcut for Android testing. Keep ordinary chat and retrieval synthetic until [the outstanding privacy checks](Audit-Findings.md#still-open) are addressed.

## Configuration

| Where | Keys |
| --- | --- |
| Root Compose env | `DB_PASSWORD`, `BRAIN_OWNER_TOKEN`, `OPENROUTER_API_KEY` required; `OPENROUTER_BASE_URL` defaults to `https://openrouter.ai/api/v1`. Compose supplies `postgres:5432`, database `roxie`, user `roxie_user`, embedder `roxie-embedder`, Brain container bind `0.0.0.0` and time zone `Asia/Kolkata`. |
| Native Brain | Use [`roxie-brain/.env.example`](../roxie-brain/.env.example): `DB_HOST`, `DB_PORT`, `DB_DATABASE`, `DB_USERNAME`, `DB_PASSWORD`, `EMBEDDER_HOST` and owner/provider keys. `BRAIN_HOST` defaults to `127.0.0.1`. Optional LangSmith settings are shown in the example; keep tracing off with private data. |
| Android | Enter a server origin (no `/api` path) and the Brain owner token at sign-in. Use HTTPS unless running the debug app with USB forwarding. |

Use existing local env files without overwriting them. The [ignore rules](../.gitignore) exclude env files except templates. For native Brain, supply reachable local DB and embedder instances; the Compose defaults do not publish those ports. `pnpm start` runs watch mode; `pnpm build` emits JavaScript for `node dist/app.js`; `pnpm typecheck`, `pnpm lint` and `pnpm test` are separate checks.

## Embedder

[`main.py`](../roxie-embedder/main.py) loads pinned `BAAI/bge-large-en-v1.5` weights on CPU and probes inference before accepting requests. Docker pins CPU PyTorch, prefetches the revision and enables offline mode at runtime. The native requirements file includes GPU dependencies; for a CPU setup follow the [Docker dependency configuration](../roxie-embedder/Dockerfile) in an isolated Python 3.11 environment. From `roxie-embedder/`, run `python -m uvicorn main:app --host 127.0.0.1 --port 5001`.

`GET /health` reports successful startup. `POST /embed` requires JSON `{"text":"..."}` with one nonblank field up to 2,000 characters and a bounded body. It returns an array of 1,024 finite values as `embedding`. Invalid inputs return validation errors; contention returns `503`. Inference runs off the event loop with one request at a time. Brain validates the result and sets an HTTP timeout. Changing embedding models requires a coordinated migration and re-embedding plan; legacy rows may lack source summaries.

## Troubleshooting and backups

- **No sign-in or reply:** verify the server address, USB forwarding for local testing, Brain `/health`, the token and provider configuration. A healthy Brain does not certify the model provider. Don't paste configuration values into a ticket.
- **Startup fails:** check migrations, volume credentials and embedder health. Brain intentionally does not listen after failed bootstrap.
- **Before a schema change:** take a protected Postgres backup. With Compose and shell permissions set restrictively (`umask 077`), a manual dump is `docker compose --env-file .env.docker exec -T postgres pg_dump -U roxie_user -d roxie -Fc > roxie-backup.dump`. Store it outside the repo and validate restores only into a separate disposable database. This is guidance, not a verified backup/restore drill or scheduled backup.
