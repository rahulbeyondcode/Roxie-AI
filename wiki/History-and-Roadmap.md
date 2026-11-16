# History and roadmap

## How Roxie got here

| Period | Change |
| --- | --- |
| Mar–Apr 2025 | TypeScript/watch setup (`dcb75ab`, `12c4f5a`), early LangChain/LangGraph and local Ollama experiments (`8511608`, `78fe7e2`). |
| May–Jun 2025 | Gemini-backed tool-calling agent, session memory, MongoDB users/grocery tools and early Qdrant setup (`127487d`, `eebbf57`, `d72ebdd`, `7dd2f6c`, `67e5740`). React web chat, Markdown and session IDs were added (`e30e6c7`, `f928ac9`, `081f609`). |
| Oct 2025–Feb 2026 | UI polish, pnpm, removal of MongoDB/Qdrant, then Compose and local embeddings (`c079235`, `ca3c345`, `d54c8bf`, `ba1e6f6`). |
| Feb 2026 | LangGraph replaced manual tool-call orchestration (`7296011`). PostgreSQL schema and seeding, LangChain v1, generic memory/profile tools and onboarding evolved through `b150d9e`, `58faa04`, `20de2ab`, `bc82d61`, `33e11c7`. |
| Text prototype repair | Local `4e20955` and incoming `4cd1a0f` independently introduced greeting. The repair removed duplicate greeting behaviour in the working tree; the merge was not committed. See the [repair audit](Audit-Findings.md). |
| Android migration | Native Kotlin and Jetpack Compose replaced the web chat in the working tree. Brain keeps the existing session and approval routes. |

These milestones use local Git history. The brainstorming stack and Android handoff described earlier snapshots; neither overrides the [current API and model](Brain.md). Gemini, MongoDB, Qdrant, the old OpenRouter model, React Native as the mobile direction, and an unguarded conversational write path are not current choices.

### Credential history

Git history contains old tracked env files and nonblank credential-like assignments under LangSmith, Tavily and Google key names. They were not printed, and their validity was not tested. Removing a file from tracking does not remove old objects or shared copies. Rotate or revoke any real exposed key and review its use; coordinate before any shared history rewrite.

## What to do next

This is a recommended order, not a delivery schedule.

1. **Verify the Android text prototype.** Review and stage deliberately, run the isolated checks in [Verification](Verification.md), and try sign-in, text chat and both approval paths on a phone. Before handling real data, resolve the [privacy and recovery gaps](Audit-Findings.md#still-open).
2. **Make core memory dependable.** Use the [memory acceptance scenarios](Memory-Design.md#acceptance-scenarios) to settle authoritative state, correction, time semantics and consent for several items. Do not expand the tool taxonomy or schedule reminders before those cases are designed.
3. **Validate native Android and finance boundaries.** Follow the proposed [Android sequence](Android.md#proposed-first-sequence) and settle the [financial opt-in decision](Transactions.md#consent-decision) before real capture. A device capability check and a synthetic parser spike do not require changing global memory policy.
4. **Later:** evaluate reminder delivery and locally hosted chat; add speech and [speaker recognition](Speaker-Identification.md) in stages. Vision, conversation summaries, integrations, household features and broader distribution are future work, not part of the current release.
