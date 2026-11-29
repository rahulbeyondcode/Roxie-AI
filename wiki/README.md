# Roxie project wiki

This is Roxie's source of truth. It separates **implemented** (in the working tree), **verified** (supported by a named check), **decided** (accepted product direction), **proposed** (not approved) and **open** (a decision or test is still needed). The current app opens to an offline voice API preview and has a separate scripted **Text chat**. Voice recording and reply playback are real; transcription, AI replies and speech synthesis use local fixtures. The old Brain has been retired.

## Start here

| Need | Canonical page |
| --- | --- |
| Product decisions, privacy principles and prompt direction | [Product](Product.md) |
| What exists now and where information goes | [Architecture](Architecture.md) |
| Voice controls, service interfaces, saved text chats and Android limits | [Android](Android.md) |
| Retired Brain API, tools, consent enforcement and schema | [Brain](Brain.md) |
| Installation, configuration, embedder, backup and troubleshooting | [Operations](Operations.md) |
| Repo map | [Repository inventory](Repository-Inventory.md) |
| What went right or wrong and what still needs fixing | [Audit findings](Audit-Findings.md) |
| Feature history, November commit reconstruction and next steps | [History and roadmap](History-and-Roadmap.md) |
| Test evidence and limits | [Verification](Verification.md) |
| Memory and reminder design, with acceptance scenarios | [Memory design](Memory-Design.md) |
| Expense capture, classification and open consent decision | [Transactions](Transactions.md) |
| Voice enrolment, speaker matching and prototype options | [Speaker identification](Speaker-Identification.md) |

Update the owning page when behaviour or a decision changes. Use links instead of copying facts into multiple pages. Verify implementation against the checkout; handoffs and old commits are evidence of intent or history, not proof of current features. Record checks and limitations separately from planned tests. Never copy local secret values, private messages or biometric data here.
