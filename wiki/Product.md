# Product vision and decisions

Roxie should reduce the user's mental load: remember what they entrust to it, understand natural requests, and help them act at the right time. Rahul is the creator and first owner, not a name to hard-code into the product. Design for one authenticated owner first; public release and monetisation are not near-term priorities.

## Confirmed direction

- **Voice-first Android preview, with Text chat available.** The app opens to tap or hold recording; Text chat is secondary and retains its offline history and approval flow. Replace the three local fake services when their contracts arrive. System assistant invocation, real phone actions, vision and receipt/screenshot understanding remain future directions. See [Android](Android.md).
- **Natural language is the interface.** No commands, forms, manual category selection, spreadsheets or manual journaling as a prerequisite. Roxie should be warm, casual, lightly playful and concise. Summarise relevant results, not raw tool output; ask one short question when ambiguity matters.
- **Remember context as well as facts.** Recall events and conversations the user chooses to preserve, link related people, places, tasks and dates, and answer both vague and exact questions. See [Memory design](Memory-Design.md).
- **Act only within consent.** Default to reactive assistance; useful suggestions, gentle nudges and authorised reminders are goals, not permission for autonomous action. Ordinary durable memory changes require explicit approval; do not automatically save every chat. The proposed [financial capture exception](Transactions.md#consent-decision) is not approved.
- **Local-first direction.** Aim for local storage and, when feasible, inference on consumer hardware. The retired Brain used a hosted model as an interim compromise. No provider is connected to the current preview. Minimise collection and disclosure, and keep correction, deletion and recovery in the design. See [current data boundaries](Architecture.md#data-boundaries).

Examples of the intended scope: household and shopping lists; tasks, deadlines and recurring or conditional reminders; amounts owed and to collect; people, meetings, events, travel and locations; and opt-in journal summaries or “what happened last week?” recall. Calendar and wearable integrations, habit insights and predictions are possibilities, not committed deliverables.

## Trust rules

Distinguish user statements, observed records, model inferences, suggestions and confirmed outcomes. Use an authoritative source for exact amounts, due dates, completion or action state. A failed lookup or empty semantic result is not proof that nothing is pending or that an event never happened. Never claim a write, purchase or reminder succeeded without a verified outcome. Preserve provenance where it matters, validate before executing, and do not invent categories, facts, amounts, priorities or missing times.

## Prompt direction

The agreed preference is a **compact JSON-formatted system prompt** with short keys, short values, and enums, booleans or lists where useful. Cover identity and mission, tone, memory and consent, time, tools, accuracy, privacy and response style. Resolve the owner name and permitted context at runtime; do not include private values in a public template or pass more to the model than necessary. Responses should still be natural text. Keep internal reasoning private.

Illustrative draft, not a runtime contract:

```json
{
  "identity": {"name": "Roxie", "scope": "single_owner", "user_name_source": "runtime_context"},
  "mission": ["reduce_mental_load", "reliable_recall", "manage_commitments"],
  "tone": ["warm", "casual", "playful", "concise"],
  "interaction": {"natural_language": true, "multi_intent_goal": true, "clarify": "material_ambiguity"},
  "memory": {"durable_storage": "requires_approval", "preserve_source": true, "allow_correction": true},
  "time": {"reference": "user_time_zone", "deadline_is_alert": false, "invent_missing_time": false},
  "tools": {"use": "when_needed", "exact_state": "authoritative_source", "success": "verified_only"},
  "accuracy": {"distinguish_fact_and_inference": true, "acknowledge_uncertainty": true},
  "privacy": {"minimise_data": true, "limit_external_disclosure": true},
  "output": {"format": "natural_conversation", "internal_reasoning": "private"}
}
```

[Brain](Brain.md#agent) documents the retired prototype's prose prompt. JSON does not enforce permissions, validate output or improve accuracy on its own.

## How to build

Use TypeScript and Node for Brain, Kotlin and Jetpack Compose for Android, and Python where useful for ML. Inspect the current code before proposing migrations, prefer the smallest design that meets the [acceptance scenarios](Memory-Design.md#acceptance-scenarios), and record material assumptions and unresolved decisions here rather than silently implementing a brainstorm.
