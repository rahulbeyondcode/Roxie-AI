# Current architecture

This page describes the current source, not a release or a design promise. Verification is recorded [separately](Verification.md).

| Component | Responsibility | Default development port |
| --- | --- | --- |
| [Android app](Android.md) | Kotlin and Jetpack Compose; microphone, voice preview, offline text chat and mock approvals | — |
| [Voice services](Android.md#voice-service-interfaces) | Local fake STT, reply and TTS implementations behind replaceable interfaces | — |
| [Embedder](Operations.md#embedder) | Standalone FastAPI and local BGE text embeddings; not called by Android | 5001 when run independently |
| [Legacy Compose](Operations.md#legacy-compose) | Retained configuration for Postgres, the embedder and the retired Brain. The full stack cannot build from current `master`. | Historical: Brain loopback on 5000 |

The current app has no Brain connection or owner sign-in flow. The manifest requests microphone access and does not request `INTERNET`. The retained `BrainApi` client and its HTTP fixture tests describe earlier work; they are not part of the running preview. See [Brain and memory](Brain.md) for the retired service's contracts and boundaries.

## Data boundaries

| Boundary | What crosses it |
| --- | --- |
| Microphone and voice services | Finished recordings become an in-memory WAV. The local STT fake consumes that buffer; no provider receives it. Recording and reply audio buffers are cleared at their respective boundaries, as described in [Android](Android.md#voice-service-interfaces). |
| Voice preview screen | The sample transcript and reply live in the screen state. They are neither inserted into chat history nor sent to another system. |
| Text chat | The saved chats, messages, drafts and mock approval details are JSON in app-private `SharedPreferences`. The active chat ID is saved too. This is local preview data, not a durable Brain memory store. |
| Voice assets | The bundled Vosk model and pre-generated eSpeak NG audio are build assets. The fake TTS reads a bundled WAV. The current voice turn does not initialise Vosk. |
| Hosted services and database | Android does not contact a hosted model, speech endpoint, embedder or database in this preview. Future adapters need a data disclosure and retention review before using personal data. |

Real transcription, AI and TTS endpoints, durable personal memory, system assistant invocation, speaker identification, notification/finance ingestion, calendar/web integrations and reminder delivery are outside the current preview. See the [roadmap](History-and-Roadmap.md#what-to-do-next).
