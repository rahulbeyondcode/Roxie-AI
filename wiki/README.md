# Roxie project wiki

This is Roxie's source of truth. It separates **implemented** (in the working tree), **verified** (supported by a named check), **decided** (accepted product direction), **proposed** (not approved) and **open** (a decision or test is still needed). Current behaviour is a single-owner text-chat prototype; voice-first assistance is the long-term vision.

## Start here

| Need | Canonical page |
| --- | --- |
| Product decisions, privacy principles and prompt direction | [Product](Product.md) |
| What exists now and where information goes | [Architecture](Architecture.md) |
| API, tools, consent enforcement and schema | [Brain](Brain.md) |
| Android chat flow and setup | [Android](Android.md#text-chat) |
| Installation, configuration, embedder, backup and troubleshooting | [Operations](Operations.md) |
| Repo map | [Repository inventory](Repository-Inventory.md) |
| What went right or wrong and what still needs fixing | [Audit findings](Audit-Findings.md) |
| Past decisions and what to work on next | [History and roadmap](History-and-Roadmap.md) |
| Test evidence and limits | [Verification](Verification.md) |
| Memory and reminder design, with acceptance scenarios | [Memory design](Memory-Design.md) |
| Native Android and assistant role | [Android](Android.md) |
| Expense capture, classification and open consent decision | [Transactions](Transactions.md) |
| Voice enrolment, speaker matching and prototype options | [Speaker identification](Speaker-Identification.md) |

Update the owning page when behaviour or a decision changes. Use links instead of copying facts into multiple pages. Verify implementation against the checkout; handoffs and old commits are evidence of intent or history, not proof of current features. Record checks and limitations separately from planned tests. Never copy local secret values, private messages or biometric data here.
