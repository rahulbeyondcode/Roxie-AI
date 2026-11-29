# History and roadmap

## How Roxie got here

| Period | Change |
| --- | --- |
| Mar–Apr 2025 | TypeScript/watch setup (`dcb75ab`, `12c4f5a`), early LangChain/LangGraph and local Ollama experiments (`8511608`, `78fe7e2`). |
| May–Jun 2025 | Gemini-backed tool-calling agent, session memory, MongoDB users/grocery tools and early Qdrant setup (`127487d`, `eebbf57`, `d72ebdd`, `7dd2f6c`, `67e5740`). React web chat, Markdown and session IDs were added (`e30e6c7`, `f928ac9`, `081f609`). |
| Oct 2025–Feb 2026 | UI polish, pnpm, removal of MongoDB/Qdrant, then Compose and local embeddings (`c079235`, `ca3c345`, `d54c8bf`, `ba1e6f6`). |
| Feb 2026 | LangGraph replaced manual tool-call orchestration (`7296011`). PostgreSQL schema and seeding, LangChain v1, generic memory/profile tools and onboarding evolved through `b150d9e`, `58faa04`, `20de2ab`, `bc82d61`, `33e11c7`. |
| 23–24 Nov 2026 | Local `4e20955` and incoming `4cd1a0f` independently introduced greeting. The pull left a conflict. The local repair removed duplicate greeting behaviour and split Brain responsibilities; the merge remained unfinished at that point. The embedder was hardened, verification was added, and the wiki consolidated the old handoffs. See the [repair audit](Audit-Findings.md). |
| 25–30 Nov 2026 | Native Android replaced the web chat. The old Brain was retired, the app moved to offline text chat, and the voice preview progressed from gestures to recording and three replaceable fake services. |

The brainstorming stack and Android handoff describe earlier snapshots; use [Architecture](Architecture.md) for what runs now. Gemini, MongoDB, Qdrant, the old OpenRouter model, React Native as the mobile direction, and unguarded conversational writes are not current choices.

## Android and voice milestones

Dates in this table describe the available work evidence. The Git references point to the reconstructed changes; their author dates follow the separate schedule below.

| Work evidence | Milestone | Reconstructed change |
| --- | --- | --- |
| 24 Nov | Pinned the CPU embedder model and dependencies, bounded input and concurrency, added health and validation checks, and consolidated the product handoffs into the wiki in place of the old overview. | `cf5b619`, `d1a3db6`–`d70065e` |
| 25 Nov | Added the native Kotlin/Compose client, Gradle build, Markdown, HTTP and approval fixtures, installation guide and Android verification. The first client still targeted the local Brain. Updated Compose health checks and env handling, added ignore rules for Android build outputs, and retired the web client. | `a08e93e`, `7a6d713`, `348de95`, `73a423a`, `34cc473` |
| 26 Nov | Retired the old Brain after taking a private local backup. Deferred the replacement Brain instead of coupling the voice work to the retired service. | `cbc4e72` |
| 27 Nov | Transitioned the HTTP client and UI away from the earlier server setup. Added offline scripted replies, mock approvals, saved conversations and drafts, history and message rewind. Styled chat and the welcome screen. | `c0ab972`, `498f080`, `47d7482` |
| 28 Nov | Trimmed trailing whitespace after Markdown rendering without losing styled text. | `8aa81bf` |
| 29 Nov | Added individual chat deletion, then moved the voice orb and waveform to the home screen with Text chat secondary. Validated tap, hold and the bottom discard bin; the latter arms from neutral to red. | `794d862`, `d383d40` |
| 29 Nov | Confirmed Waydroid's microphone path with a short sample clip. Added first-use permission, real in-memory capture and cleanup. With no installed STT or TTS service in the Waydroid image, prototyped English recognition using bundled Vosk and spoke existing scripted replies with eSpeak NG WAVs. In that version, finished transcripts used the active chat and mock approvals. | `6f7738b` |
| 29 Nov, before the service preview | Temporarily replaced recognition and replies with direct playback of the recorded clip once, then cleared the audio. The owner reported that live recording and playback worked. The direct playback version did not write text or chat messages. | `5166aed` |
| 30 Nov | Replaced clip replay with record → fake STT → fake AI reply → fake TTS → play the reply. Showed the sample text on the voice screen, kept the audio in memory, and kept the fake turn out of Text chat. The three interfaces are ready for real adapters when the contracts arrive. | `184da80` |

Device and build evidence is in [Verification](Verification.md#android-and-voice-checks). The [Android page](Android.md) describes the final behaviour rather than the earlier experiments.

## November commit reconstruction and master sync

- The project had accumulated uncommitted Android, embedder and wiki work. Git history, reflogs, editor history and local source snapshots provided feature evidence for 24–30 November; 23 November showed the unfinished pull. No Roxie source changes were recovered for 12–22 November.
- At the owner's request, 19 non-empty commits were published with one scheduled author date per day from **12–30 November 2026**. The [published range](https://github.com/rahulbeyondcode/Roxie-AI/compare/4cd1a0f...184da80) includes evidence-backed changes split into reviewable units. Each commit message names its source evidence and carries a `Reconstruction-Date` marker. The assigned author dates are not claims about the original work dates; the committer timestamps record the actual reconstruction.
- The first push advanced GitHub's `master` from `4cd1a0f` by fast-forward. It came from a temporary worktree because local `master` still pointed at `4e20955` with the old unfinished merge. A plain `git log` in the original checkout therefore showed the older local history.
- The first CI run failed because `sdkmanager` was absent from the runner. `bfa1731` added Android SDK setup and passed. See [verification](Verification.md#repository-and-ci-checks).
- Before syncing the original checkout, its files, index and merge metadata were backed up privately. `ce2c54b` joined the published history and local `4e20955`. The local commit changed eight paths already retired from `master`; the merge preserved its history and kept the published source tree. The old merge state was cleared, local `master` was moved to the verified GitHub tip, and the temporary branch and worktree were removed.
- After reconciliation, the normal checkout was clean, local and remote `master` had zero commits of divergence, and Git listed one worktree. The repository uses its normal HTTPS fetch URL and an authenticated SSH push URL. A plain `git push --dry-run` returned `Everything up-to-date`.

### Credential history

Git history contains old tracked env files and nonblank credential-like assignments under LangSmith, Tavily and Google key names. They were not printed, and their validity was not tested. Removing a file from tracking does not remove old objects or shared copies. Rotate or revoke any real exposed key and review its use; coordinate before any shared history rewrite.

## What to do next

This is a recommended order, not a delivery schedule.

1. **Integrate the voice services when the contracts are available.** Replace the STT, reply and TTS fakes behind the [existing interfaces](Android.md#voice-service-interfaces). Verify live speech, reply audio, cancellation and provider failure on the target phone. Keep the fake path usable for development checks.
2. **Connect a replacement Brain separately.** Agree on authentication, privacy, retention, and the [memory acceptance scenarios](Memory-Design.md#acceptance-scenarios) before handling real personal data. Preserve explicit approval for real memory writes. The retired endpoints do not define the new contract.
3. **Validate native Android and finance boundaries.** Follow the proposed [Android sequence](Android.md#proposed-first-sequence) and settle the [financial opt-in decision](Transactions.md#consent-decision) before real capture. A device capability check and a synthetic parser spike do not require changing global memory policy.
4. **Later:** evaluate reminder delivery, locally hosted inference, and [speaker recognition](Speaker-Identification.md). Vision, conversation summaries, household features and broader distribution remain future work.
