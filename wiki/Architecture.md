# Current architecture

This page describes the **working tree**, not a release or a design promise. Verification is recorded [separately](Verification.md).

| Component | Responsibility | Default development port |
| --- | --- | --- |
| [Android app](Android.md) | Kotlin and Jetpack Compose; owner sign-in, text chat, approval cards | — |
| [Brain](Brain.md) | Express 5 and TypeScript ESM; LangChain agent, session and approval policy, routes and data tools | 5000 |
| [Embedder](Operations.md#embedder) | FastAPI and local BGE text embeddings | 5001 |
| PostgreSQL 16 + pgvector | Profile facts, memory JSON, categories and similarity queries | 5432 |

The Android app connects to Brain. Brain calls the hosted chat provider, queries PostgreSQL, and sends text to the separate embedder when it needs a vector. Compose runs the three backend services only. See [Operations](Operations.md) for network and setup details.

## Data boundaries

| Boundary | What crosses it |
| --- | --- |
| Android | Owner token, draft and transcript in app memory; sign-out or process death clears them. Approval cards contain the proposed values. |
| Brain | Thread checkpoints, pending actions and latest decision receipt are in-process, not durable chat history. Session limits and expiry are in [Brain](Brain.md#sessions-and-approval). |
| Database | Durable profile and memory rows, category names, summaries for newer writes and vectors. A retained volume survives container recreation. |
| Local embedder | Category names, query text and proposed memory summaries. It does not store memory records. A vector can be computed **before approval** to preview the actual category or update; the memory and vector are not committed until approval. |
| Hosted model | User messages, agent conversation context and tool results needed on a turn. The full profile is no longer injected automatically; values read by tools can still be sent. OpenRouter or its upstream provider may handle this data; retention and routing policies were not verified. |
| Logs and tracing | Application errors avoid printing raw queries or memory payloads. Compose sets tracing off; native tracing depends on host settings. Do not enable tracing with private data without reviewing its destination and retention. |

Deleting a row does not erase copies already present in an open transcript, checkpoint, backup or external provider. There is no cross-system deletion workflow. Local persistence and local embeddings **do not** mean chat inference is local.

No voice, assistant-role integration, speaker identification, notification/finance ingestion, calendar/web integrations or reminder delivery is implemented here. See [roadmap](History-and-Roadmap.md#what-to-do-next).
