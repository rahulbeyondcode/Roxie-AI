# Android transaction tracking

**Confirmed product requirement, not implemented:** Detect eligible bank, UPI and SMS transaction alerts, record expenses automatically when permitted, ask what an unclear payment was for, and reuse the owner's corrections when a similar transaction occurs. The owner must be able to review, correct, recategorise and delete records. This is expense tracking, not payment initiation.

## Consent decision

Automatic durable capture conflicts with the ordinary memory approval policy. A **proposed, unapproved** exception is a revocable standing opt-in for selected sources and transaction types, with clear review, pause and deletion controls. Decide separately whether one category correction also authorises a reusable rule. Until the owner approves the exception and its scope, do not enable automatic durable capture or treat Android Notification Access as application consent.

## Capture scope

Evaluate Android's [`NotificationListenerService`](https://developer.android.com/reference/android/service/notification/NotificationListenerService) after the user enables Notification Access in Settings. It observes accessible posted notifications, not the SMS inbox. Content can be delayed, hidden, grouped, replaced, truncated or absent; a single transaction can generate alerts from several sources. Check reconnect, permission revocation, Android/OEM restrictions and battery behaviour. Whether to add actual SMS inbox access, subject to current platform and distribution policy, is open.

## Proposed processing and data model

1. Restrict capture to approved sources. Extract source app/sender, direction, amount/currency, merchant/payee, event time, reference and account/card suffix where available. Keep capture time separate. Prefer deterministic templates and strict validation; parser architecture and any external model fallback are not decided.
2. **Deduplicate before categorising.** Prefer scoped transaction references. Without a reference, combine sender, amount, suffix and time conservatively; don't merge two same-amount purchases merely because they're close together. Similarity is not transaction identity.
3. Apply scoped rules or previous corrections if supported by the evidence. Ask a short question when the purpose is unclear. The same merchant can serve different purposes; preserve exceptions and make learning reversible. Keep source and correction provenance. A normal expense is not the `money_i_owe` liability category.
4. Evaluate dedicated transaction records, source/fingerprint metadata, merchant rules, and a correction trail; those are candidate entities, not tables or routes that exist. A suggested flow is capture → parse → deduplicate → classify or ask → record/review → optionally correct. Whether recording and classification are independent states, so uncategorised entries remain visible, is open.

Prefer on-device or owner-controlled processing. Define encryption at rest/in transit, retention, redaction, correction, offline queue and sync before handling real alerts. Do not log raw alerts, include credentials in the app, or forward financial content to a hosted LLM without an explicit policy. Brain's authenticated `/api/ask` is a chat endpoint, **not** a financial ingestion contract. Any ingestion API needs its own authentication, validation and idempotency design.

## Acceptance fixtures

- “₹250 spent at Zomato using HDFC card” becomes one debit with merchant and provenance; a duplicate SMS/UPI notification must not create a second transaction.
- “₹300 paid to XYZ” prompts “What was this ₹300 for?” when unclear. A user-approved classification can help with later similar payments, but a correction or exception must override it without losing provenance.
- Test missing or redacted alerts, repeated purchases with no reference, refunds, reversals, credits, transfers, card repayments, failed transactions and cash withdrawals. Agree which types count as spending and what is visible offline before treating the output as a reliable ledger.
