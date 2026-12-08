# ADR 0012: Transactional Outbox for all domain events

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

Several operations write to Postgres **and** publish a message (SQS/SNS). There is no transaction spanning both systems (*dual write*):

```
✔ COMMIT: reservation CONFIRMED, payment CAPTURED
✘ publishing ReservationConfirmed to SNS fails
→ customer paid and never receives the ticket
```

## Decision

Every domain event published externally goes through the **Transactional Outbox**:

1. The use case writes the event to the `outbox_event` table **in the same transaction** as the state change.
2. A **relay** (scheduled job, every ~1 s) reads the pending events, publishes them to the destination (SQS/SNS) and marks them as published.
3. The relay uses `SELECT ... FOR UPDATE SKIP LOCKED` to work with **multiple replicas** without publishing the same event in parallel.
4. Publishing failures keep the event pending, with an attempt count and backoff.
5. **At-least-once** delivery: every consumer is **idempotent** (NFR03), deduplicating by `eventId`.

Table (proposed):

| Column | Description |
|---|---|
| `id` | Event UUID (used for deduplication by the consumer) |
| `aggregate_type` / `aggregate_id` | E.g., `Reservation` / `<uuid>` |
| `event_type` | E.g., `ReservationConfirmed` |
| `payload` | JSON |
| `destination` | Destination queue or topic |
| `deliver_at` | For delayed messages (e.g., expiration = `expiresAt`) |
| `created_at`, `published_at`, `attempts`, `last_error` | Bookkeeping |

Delayed messages: the relay computes `DelaySeconds = deliver_at - now` (max. 900 s on SQS) when publishing.

## Alternatives considered

- **Publish directly after COMMIT**: simple, but loses messages on failures.
- **Rely on sweep jobs**: works for expiration, but there is no natural sweep for "generate tickets for a confirmed reservation".
- **CDC with Debezium**: reads the Postgres log and publishes, with no custom relay. It is robust, but adds Kafka Connect/Debezium to the infrastructure; left as a future evolution.
- **Spring Modulith Event Publication Registry**: implements something similar, but hides the mechanism. Implementing it by hand has more learning value.

## Consequences

- ✅ No event is lost: the database state and the intent to publish are atomic.
- ✅ The `outbox_event` table becomes an auditable event history.
- ⚠️ Extra latency (up to ~1 s) between commit and publication.
- ⚠️ Possible duplicates, which requires idempotent consumers.
- ⚠️ The table grows: a cleanup routine for old published events is needed.
