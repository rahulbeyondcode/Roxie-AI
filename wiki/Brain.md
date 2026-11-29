# Brain and memory

**Historical reference.** The Express/TypeScript Brain was retired on 26 November 2026. Its source was backed up locally before the removal; the API, schemas and tools below describe the last local repaired prototype, not an active service or a contract for the new Brain. An [earlier published version](https://github.com/rahulbeyondcode/Roxie-AI/tree/4cd1a0f8571b2cc08364da05a2027f4e9f340259/roxie-brain) predates that refactor. The current app uses [local preview services](Android.md#voice-service-interfaces).

In the retired version, `app.ts` validated configuration, applied database migrations and seeded missing categories before listening. Startup failure exited rather than serving chat. Health queried the database without probing the provider or embedder. Shutdown closed HTTP and the database pool. There is no replacement Brain running in the current checkout.

## HTTP API

The old `http.ts` used one owner bearer token for all `/api` routes and in-process rate limits. All bodies below were JSON. `thread_id` was a UUID issued by Brain.

| Route | Body | Result |
| --- | --- | --- |
| `GET /health` | None; no owner token | `200` with `{"status":"ok"}` or `503` when the DB check fails. |
| `POST /api/session` | None required | `201`, `{thread_id}`. |
| `POST /api/greet` | `{thread_id}` | `{message}`. A local time-of-day greeting using the owner's nonblank stored name, or a name prompt. Cached per session; no agent call and no write. |
| `POST /api/ask` | `{thread_id, query}` | `{message}` and, for a proposed change, `action: {id, expiresAt, title, details}`. A chat request sent during a pending proposal returns the same card and `accepted: false`; it is not processed. |
| `POST /api/approval` | `{thread_id, action_id, decision}`; `approve` or `decline` | `{message}` with the actual outcome or uncertainty. Cannot supply replacement action data. |
| `POST /api/session/close` | `{thread_id}` | `204`, closes the session and removes its checkpoint; an active session returns `409`. |

Chat requires nonblank text of at most 4,000 characters after trimming. Invalid input returns `400` (`413` for an oversized body); invalid auth returns `401` until throttled. A missing/expired session returns `404`. In-flight conflicts, turn limits and stale proposals return `409` where applicable. Provider failures are mapped to short public errors, without upstream details.

## Sessions and approval

The old `sessions.ts` allowed up to 32 sessions, 30 attempted chat turns per session and 30 minutes idle time. It serialised requests using a thread by rejecting overlap. Restart lost all sessions. One proposed change could be pending per session for five minutes.

Tools prepared server-owned actions; the card displayed the resolved values. Only the approval handler could apply a write for its session and action ID. A typed “yes”, decline or expiry did not write. The last decision receipt could be replayed in the same live session for a matching retry without executing again. Restarts did not retain receipts. If the apply outcome was uncertain, the stored record needed inspection before any retry. [Product consent policy](Product.md#confirmed-direction) covers the intended policy beyond this prototype.

## Agent

The old `chat.ts` used LangChain `createAgent`, LangGraph `MemorySaver` and `ChatOpenAI` pointed at OpenRouter by default. The configured model was `z-ai/glm-4.5-air:free` at temperature `0.3`; live availability and tool compatibility were not verified. Prompts in `helpers/config.ts` were prose. They did not hard-code a private name. The greeting used the stored name directly; it was not automatically injected in every chat turn.

An absent or blank `name` put a turn in onboarding mode. Only `set_profile` was advertised then; the wrapper in `tools/contracts.ts` also enforced that restriction at execution. The prompt asked for `name`, but the wrapper allowed other valid `set_profile` proposals during onboarding. HTTP success alone did not prove a write.

## PostgreSQL

The old `db/schema.ts` applied numbered migrations in a transaction with an advisory lock and recorded versions in `roxie_migrations`.

| Table | Contents |
| --- | --- |
| `categories` | Unique `name` (`VARCHAR(100)`), nullable `vector(1024)`, creation time and usage count. Count reflects store operations, not the number of active rows. |
| `data_store` | ID, category foreign key, JSONB data, nullable `vector(1024)`, creation/update timestamps and nullable `search_summary`. Older rows may have no saved summary. |
| `user_profile` | Unique key, value, category and timestamps, global to the single owner. |

The two vector columns have HNSW cosine indexes; memory also has a category-ID index. Existing domain timestamps are `TIMESTAMP` without time zone. There are no pending-task constraints, owner partitions, persisted chats or per-record embedding model versions.

The old `db/seed.ts` filled missing exact seed names using conflict-safe inserts, without deleting rows:

```text
shopping_groceries, shopping_clothes, shopping_electronics, shopping_other,
personal_tasks, work_tasks, borrowed_items, lend_items, money_owed_to_me,
money_i_owe, calendar_events, personal_notes, personal_contacts
```

The old `helpers/category-helper.ts` chose the nearest category within cosine distance `0.25` (similarity ≥ `0.75`), then tried the normalised fallback name if none qualified. It showed the resolved name before approval. The category write/count and memory insert shared a transaction. Category accuracy was not verified, and the final list model is open.

## Registered tools

The old `tools/index.ts` registry listed nine model-facing tools; they were not separate HTTP endpoints.

| Tool | Contract |
| --- | --- |
| `getCurrentDateTime` | Returns server-local date, time and time zone. |
| `store_data` | Proposes a record from `content`, an object in a JSON string and a fallback `category`. |
| `search_data` | Semantic query with optional exact category; default limit 5. Nearest is not necessarily relevant. |
| `retrieve_data` | Newest records, optionally in one exact category; default limit 10. |
| `update_data` | Proposes an ID-based shallow object patch; requires a fresh search summary and vector. |
| `delete_data` | Proposes deletion of one ID. |
| `set_profile` | Proposes storing or replacing a validated key, value and category. |
| `delete_profile` | Proposes deleting an exact key; removing `name` returns later turns to onboarding. |
| `list_profile` | Reads profile facts, optionally by exact key; default limit 10. |

List/search limits were capped at 20. Edits and deletes used a row-version check to prevent applying a stale preview. No tool provided task status, date-filtered scheduling, multi-item confirmation or notification delivery.

## Historical data boundaries

- Thread checkpoints, pending actions and decision receipts were in process. PostgreSQL persisted profile facts, memory rows, summaries and vectors; it did not persist chat history.
- The embedder received category names, queries and proposed memory summaries without storing memory rows. A preview could compute a vector before approval; the memory and vector were committed only after approval.
- Hosted inference could see chat context and tool results, including values returned by profile reads. OpenRouter and upstream retention and routing were not verified. Compose disabled tracing by default; native tracing depended on host settings.
- Row deletion did not erase copies in transcripts, checkpoints, backups or provider systems. There was no cross-system deletion workflow.
