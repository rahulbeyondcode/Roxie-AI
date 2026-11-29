# Memory, retrieval and reminders

This page defines target behaviour. The [retired Brain](Brain.md) had generic profile and memory tools; the current Android preview only simulates memory approvals. There is no validated batch extraction, due-date/status model or notification scheduler.

## Decisions and open design

- **Wanted:** narrative recall with source context and links among people, tasks, times, places and intentions. Keep explicit list membership, inferred category, due date, alert time, location/event condition and completion status distinct. One authoritative record can appear in multiple views.
- **Rejected:** CRUD tools for each life domain, treating six to nine broad tools as the final solution, rigid forms, speculative graph/tagging systems, and unvalidated free-form facts. The prototype's tools are not an endorsement of its final taxonomy.
- **Proposed, not chosen:** a source journal, vector lookup for fuzzy recall, lightweight links, structured records for exact facts, and separate memory/execution/reasoning responsibilities. Generic interfaces may help, but still need domain validation, authorisation and predictable execution.
- **Open:** which material becomes durable, what an approved multi-item change looks like, which fields are authoritative, how category suggestions and corrections work, and how exact filters, fuzzy recall, source links and correction coexist. Decide the semantics of date-only requests, conditional triggers, recurring reminders, authorised proactivity, and delivery/retry when the device is asleep or offline. Do not pick a default time from an illustrative example.

Resolve relative dates from the utterance time in the user's time zone, accounting for daylight saving where relevant. Preserve the source time separately from the target date or time. A deadline or time window is not a scheduled alert. Clarify missing consequential details rather than converting them into an arbitrary UTC timestamp.

## Acceptance scenarios

These are design fixtures, not passing tests. Use all four to validate any new routing, schema or retrieval design.

| Scenario | Input and expected behaviour |
| --- | --- |
| A — Multiple intents | “Remember that I want to buy tomatoes, a TV and ₹1,000 from Akshay.” Separate grocery and general purchase intentions from a possible receivable. Clarify the money wording if needed. Do not turn money into a shopping item or assign alert times. All confirmed records should be discoverable in a cross-category pending view. |
| B — Relative dates and completion | In the user's time zone: Sat 4 Oct 2025, “buy tomatoes on upcoming Monday”; Sun 5 Oct, “remind me about buying milk and potatoes tomorrow”; Mon 6 Oct, “remind me about buying salt and sugar before 4 PM today.” All target Mon 6 Oct. The first two inputs supply a date but no exact alert time; “before 4 PM” is a deadline, not permission to set an alert at 3:30 or 4. The day's list shows all five items; completing tomatoes leaves the rest pending. A broad pending query includes overdue open items. |
| C — Explicit list vs topic | In sequence: remember tomatoes; add salt to the household purchase list; buy a TV the coming day; buy pants when going to Kochi the next day. Preserve the explicit list for salt even if it also fits groceries; don't put the TV or pants on that list just because it was recently mentioned. Preserve the trip/location condition separately from date context. No location source or category-precedence rule has been selected. |
| D — Exact vs fuzzy retrieval | “Anything pending?”, “What do I need to buy today?” and “What groceries are pending?” need authoritative status/date/list filters; “What did I say about Akshay?”, “Did I mention buying clothes?” and “What happened last week?” need relevant context, sources and, where appropriate, the correct date window. “What am I forgetting?” needs a clearly stated search scope, not a claim of exhaustive recall. |
