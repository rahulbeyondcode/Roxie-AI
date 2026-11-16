# Repository inventory

Map of project files in the **working tree**, including new code not yet staged. Links point to working copies, not index stages. The wiki is indexed by its own [home page](README.md). Local credentials, installed dependencies, generated builds, editor settings and Git internals are not project source.

## Root and CI

- [Compose](../docker-compose.yml), [Compose env template](../.env.docker.example) and [ignore rules](../.gitignore): local service setup and safe handling of development files.
- [Verification workflow](../.github/workflows/verify.yml): JS install checks, lint, typecheck/build, fixtures, Python syntax and Compose validation.

## Brain

| Area | Files |
| --- | --- |
| Build and config | [Manifest](../roxie-brain/package.json), [lockfile](../roxie-brain/pnpm-lock.yaml), [build allowlist](../roxie-brain/pnpm-workspace.yaml), [TypeScript](../roxie-brain/tsconfig.json), [ESLint](../roxie-brain/eslint.config.js), [Prettier](../roxie-brain/.prettierrc), [Dockerfile](../roxie-brain/Dockerfile), [Docker ignore](../roxie-brain/.dockerignore), [env template](../roxie-brain/.env.example) |
| Server and agent | [Entry/startup](../roxie-brain/src/app.ts), [Express routes and approval](../roxie-brain/src/http.ts), [sessions](../roxie-brain/src/sessions.ts), [LangChain agent](../roxie-brain/src/chat.ts) |
| Database | [Pool and transactions](../roxie-brain/src/db/index.ts), [schema and migrations](../roxie-brain/src/db/schema.ts), [category seeds](../roxie-brain/src/db/seed.ts) |
| Helpers | [Environment validation](../roxie-brain/src/helpers/env.ts), [model/port constants and prompts](../roxie-brain/src/helpers/config.ts), [embedding client](../roxie-brain/src/helpers/get-embeddings.ts), [category resolution](../roxie-brain/src/helpers/category-helper.ts), [owner name lookup](../roxie-brain/src/helpers/profile-loader.ts), [public HTTP errors](../roxie-brain/src/helpers/utils.ts) |
| Tool framework | [Registry](../roxie-brain/src/tools/index.ts), [validation and proposal wrappers](../roxie-brain/src/tools/contracts.ts) |
| Tool implementations | [Clock](../roxie-brain/src/tools/getCurrentDateTime.ts), [store](../roxie-brain/src/tools/storeData.ts), [search](../roxie-brain/src/tools/searchData.ts), [retrieve](../roxie-brain/src/tools/retrieveData.ts), [update](../roxie-brain/src/tools/updateData.ts), [delete](../roxie-brain/src/tools/deleteData.ts), [profile set](../roxie-brain/src/tools/setProfile.ts), [profile list](../roxie-brain/src/tools/listProfile.ts), [profile delete](../roxie-brain/src/tools/deleteProfile.ts) |
| Tests | [HTTP fixture](../roxie-brain/test/http.test.ts), [agent/pgvector fixture](../roxie-brain/test/db.test.ts) |

## Embedder

- [FastAPI service](../roxie-embedder/main.py), [Dockerfile](../roxie-embedder/Dockerfile) and [Docker ignore](../roxie-embedder/.dockerignore).
- [Native requirements](../roxie-embedder/requirements.txt) and [Docker requirements](../roxie-embedder/requirements-docker.txt): the latter is paired with separately installed CPU torch.

## Android

| Area | Files |
| --- | --- |
| Build and setup | [Install guide](../roxie-android/README.md), [Gradle settings](../roxie-android/settings.gradle.kts), [app build](../roxie-android/app/build.gradle.kts), [manifest](../roxie-android/app/src/main/AndroidManifest.xml) |
| UI | [Activity and theme](../roxie-android/app/src/main/java/dev/roxie/chat/MainActivity.kt), [sign-in, conversation and approvals](../roxie-android/app/src/main/java/dev/roxie/chat/ChatScreen.kt), [Markdown](../roxie-android/app/src/main/java/dev/roxie/chat/ChatMarkdown.kt) |
| API and state | [Brain HTTP client](../roxie-android/app/src/main/java/dev/roxie/chat/BrainApi.kt), [chat state](../roxie-android/app/src/main/java/dev/roxie/chat/ChatViewModel.kt), [HTTPS policy](../roxie-android/app/src/main/res/xml/network_security_config.xml), [debug loopback exception](../roxie-android/app/src/debug/res/xml/network_security_config.xml) |
| Tests | [HTTP client](../roxie-android/app/src/test/java/dev/roxie/chat/BrainApiTest.kt), [chat state](../roxie-android/app/src/test/java/dev/roxie/chat/ChatViewModelTest.kt), [Markdown safety](../roxie-android/app/src/test/java/dev/roxie/chat/ChatMarkdownTest.kt) |
