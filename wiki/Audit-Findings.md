# Audit findings

This is a development audit, not a release or security certification. [Verification](Verification.md) records which behaviours were tested.

## What went right

- Separating browser, Brain, embedder and database made each part independently testable. PostgreSQL with JSONB and pgvector kept structured records and vector queries in one store.
- Separating conversation state from approved data made it possible to add an execution-time approval boundary without making chat durable. Generic tools are useful for this prototype; they do not settle the product's tool-proliferation problem.
- Shared tool validation, parameterised SQL, fixture-backed tests and an isolated embedder give a workable baseline for further changes.

## What went wrong and changed

| Previous issue | Working-tree repair |
| --- | --- |
| Root ignore and Compose files contained only `1`; env files and builds were visible to Git. | Ignore and Compose configuration restored; loopback publishing, required secrets and templates added. |
| Greeting merge left conflict markers, a duplicate typing component and two routes. Model-generated greeting could take tool actions. | One component and route; read-only greeting without an agent call. Git merge state is tracked in [History](History-and-Roadmap.md#how-roxie-got-here). |
| Chat lacked authentication and relied on prompt wording for consent; full profile was injected and private values could be logged. | Local owner bearer token, bounded sessions, explicit approval, selective profile reads and public-safe errors. Read the remaining privacy limitations below. |
| Brain could listen after startup failure; seeding could delete categories; store/update paths could leave inconsistent state. | Fail-fast migration/seed startup, conflict-safe seeds, transactional stores and stale-row checks. |
| Brain typecheck, lint and plain Node imports failed; web had compile and dependency setup blockers. | Bounded agent type inference, Node ESM imports, corrected lint configuration, pinned pnpm and CI definitions. |
| Browser failures were mostly silent; assets were oversized; embedder accepted unvalidated input. | Retry/error presentation and draft retention, smaller active assets, bounded embedder input and response validation. |

## Still open

| Priority | Remaining work |
| --- | --- |
| Before real personal data | Review hosted model/tool data disclosure and retention, native tracing, historical credentials and backup/restore. Keep deployment local until stronger device auth and encrypted transport are designed. Current shared owner token is not multi-user isolation; Postgres startup and runtime use the same role. |
| Before reliable daily use | Verify a clean Compose image build/start, live provider behaviour and Android accessibility flows. Approval receipts and sessions are in memory; durable idempotency, audit/recovery, and reliable handling of lost responses across restarts are not implemented. Check concurrency beyond the fixtures, including profile changes across threads. |
| Before precise memory/reminders | Test relevance cutoffs and category matching with realistic synthetic data. Add source provenance, exact status/date semantics and query coverage only after the [memory design](Memory-Design.md) is agreed. Nearest matches and recent rows are not authoritative. |
| Later cleanup | Review inactive artwork/components and dependencies before removal. Finish dependency/security and licence review, least-privilege DB roles, backup automation and a production deployment plan. |
