# Audit findings

This is a development audit, not a release or security certification. [Verification](Verification.md) records which behaviours were tested.

## What went right

- In the retired stack, separating the browser, Brain, embedder and database made each part independently testable. PostgreSQL with JSONB and pgvector kept structured records and vectors in one store.
- Separating approval from conversation state let the old Brain enforce consent at execution. Shared validation, parameterised SQL and fixture tests are useful evidence for the replacement design; they do not settle the final memory schema or tool taxonomy.
- Android keeps capture, orchestration and playback separate. The three local fixtures exercise the voice sequence without a provider, and keeping fake voice turns out of Text chat preserves the existing saved chats and drafts.

## What went wrong and changed

| Issue | Outcome |
| --- | --- |
| Root ignore and Compose files contained only `1`; env files and builds were visible to Git. | Ignore and Compose configuration restored; loopback publishing, required secrets and templates added. |
| Greeting merge left conflict markers, a duplicate typing component and two routes. Model-generated greeting could take tool actions. | The historical repair used one component and route and a read-only greeting. The unfinished Git merge was later cleared during [master reconciliation](History-and-Roadmap.md#november-commit-reconstruction-and-master-sync). |
| The old Brain lacked authentication and relied on prompt wording for consent; full profile was injected and private values could be logged. | The historical repair added an owner bearer token, bounded sessions, explicit approval, selective profile reads and public-safe errors. Those findings inform the replacement; its API is still open. |
| Brain could listen after startup failure; seeding could delete categories; store/update paths could leave inconsistent state. | Fail-fast migration/seed startup, conflict-safe seeds, transactional stores and stale-row checks. |
| Brain typecheck, lint and plain Node imports failed; web had compile and dependency setup blockers. | Bounded agent type inference, Node ESM imports, corrected lint configuration, pinned pnpm and CI definitions. |
| Browser failures were mostly silent; assets were oversized; embedder accepted unvalidated input. | Retry/error presentation and draft retention, smaller active assets, bounded embedder input and response validation. |
| Waydroid had microphone capture but no STT or TTS service. | Verified the input with a short local clip, then used Vosk and pre-generated replies for the first prototype. Confirmed direct playback separately before switching to the replaceable fake pipeline. |
| The old checkout's `master` diverged and had an unfinished merge on paths that were later retired. | Preserved the local-only commit and pre-sync state, pushed a tree-preserving merge, synced local and remote `master`, and removed the temporary worktree. |
| GitHub's first Android run had no `sdkmanager` on its path. | Added Android SDK setup before Gradle. The [subsequent runs](Verification.md#repository-and-ci-checks) passed. |

## Still open

| Priority | Remaining work |
| --- | --- |
| Before real personal data | Review what each new speech or AI provider receives and retains, tracing, historical credentials, device authentication, encrypted transport, and backups. The old shared owner token did not provide multi-user isolation. |
| Before reliable daily use | Integrate and test the real voice endpoints, failure and timeout paths, target-device audio and Android accessibility flows. The Compose file still references the removed Brain; fresh stack start, durable idempotency, audit/recovery and concurrency are work for the replacement backend. |
| Before precise memory/reminders | Test relevance cutoffs and category matching with realistic synthetic data. Add source provenance, exact status/date semantics and query coverage only after the [memory design](Memory-Design.md) is agreed. Nearest matches and recent rows are not authoritative. |
| Later cleanup | Review inactive artwork/components and dependencies before removal. Finish dependency/security and licence review, least-privilege DB roles, backup automation and a production deployment plan. |
