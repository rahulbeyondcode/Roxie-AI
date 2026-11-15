# Brain and memory

[`app.ts`](../roxie-brain/src/app.ts) validates configuration, applies database migrations and seeds missing categories before listening. Startup failure exits rather than serving chat. The health check is a database query, not a provider or embedder probe. Shutdown closes HTTP and the database pool.

## HTTP API

[`http.ts`](../roxie-brain/src/http.ts) uses one owner bearer token for all `/api` routes and in-process rate limits. All bodies below are JSON. `thread_id` is a UUID issued by Brain, not an optional client identifier.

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

[`sessions.ts`](../roxie-brain/src/sessions.ts) allows up to 32 sessions, 30 attempted chat turns per session and 30 minutes idle time. Requests using a thread are serialised by rejecting overlap. Restart loses all sessions. One proposed change can be pending per session for five minutes.

Tools prepare server-owned actions; the card displays the resolved values. A write can only be applied by the approval handler for that session and action ID. A typed “yes” does not approve; decline or expiry does not write. The last decision receipt can be replayed in the same live session for a matching retry without executing again; it is not durable idempotency across restarts. If the apply outcome cannot be confirmed, inspect the stored record before retrying. [Product consent policy](Product.md#confirmed-direction) covers the intended policy beyond this prototype.

## Agent

[`chat.ts`](../roxie-brain/src/chat.ts) uses LangChain `createAgent`, LangGraph `MemorySaver` and `ChatOpenAI` pointed at OpenRouter by default. The configured model is `z-ai/glm-4.5-air:free` at temperature `0.3`; live availability and tool compatibility are unverified. Prompts in [`config.ts`](../roxie-brain/src/helpers/config.ts) are prose, not the planned JSON format. No private name is hard-coded into them. The name is used directly by the greeting and is not automatically injected in every chat turn.

An absent or blank `name` puts a turn in onboarding mode. Only `set_profile` is advertised then; the [tool wrapper](../roxie-brain/src/tools/contracts.ts) enforces the onboarding restriction at execution too. The prompt asks for `name`, but the wrapper allows other valid `set_profile` proposals during onboarding. Tool failures can be reported in a chat response; HTTP success alone does not prove a write.

## PostgreSQL

[`schema.ts`](../roxie-brain/src/db/schema.ts) applies numbered migrations in a transaction with an advisory lock and records versions in `roxie_migrations`.

| Table | Contents |
| --- | --- |
| `categories` | Unique `name` (`VARCHAR(100)`), nullable `vector(1024)`, creation time and usage count. Count reflects store operations, not the number of active rows. |
| `data_store` | ID, category foreign key, JSONB data, nullable `vector(1024)`, creation/update timestamps and nullable `search_summary`. Older rows may have no saved summary. |
| `user_profile` | Unique key, value, category and timestamps, global to the single owner. |

The two vector columns have HNSW cosine indexes; memory also has a category-ID index. Existing domain timestamps are `TIMESTAMP` without time zone. There are no pending-task constraints, owner partitions, persisted chats or per-record embedding model versions.

[`seed.ts`](../roxie-brain/src/db/seed.ts) fills missing exact seed names using conflict-safe inserts, without deleting rows:

```text
shopping_groceries, shopping_clothes, shopping_electronics, shopping_other,
personal_tasks, work_tasks, borrowed_items, lend_items, money_owed_to_me,
money_i_owe, calendar_events, personal_notes, personal_contacts
```

[`category-helper.ts`](../roxie-brain/src/helpers/category-helper.ts) chooses the nearest category within cosine distance `0.25` (similarity ≥ `0.75`), then tries the normalised fallback name if none qualify. The resolved name is shown before approval. The category write/count and memory insert share a transaction. This is a prototype strategy, not verified category accuracy or a final list model.

## Registered tools

The [registry](../roxie-brain/src/tools/index.ts) lists nine model-facing tools, not separate HTTP endpoints.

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

List/search limits are capped at 20. Edits and deletes use a row-version check to prevent applying a stale preview. No tool provides task status, date-filtered scheduling, multi-item confirmation or notification delivery.
