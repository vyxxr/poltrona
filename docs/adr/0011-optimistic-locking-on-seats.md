# ADR 0011: Optimistic locking for seat concurrency

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

NFR01 requires that a seat never has two active reservations. The "read → check → save" pattern (*check-then-act*) fails with concurrent requests:

```
Ana:   reads F12 → AVAILABLE
João:  reads F12 → AVAILABLE
Ana:   saves F12 = HELD
João:  saves F12 = HELD   ← overwrites Ana's reservation
```

## Decision

Use **optimistic locking** with a version column on the `showtime_seat` table (the seat **in a showtime**, see [ADR 0015](0015-cinema-domain.md)):

- `ShowtimeSeat` has `status` (`AVAILABLE`, `HELD`, `SOLD`) and `version`.
- The rule "only reserve if `AVAILABLE`" lives in the **domain** (`showtimeSeat.hold(reservationId)`).
- The persistence adapter maps `version` with `@Version` (JPA). The `UPDATE` includes `WHERE version = ?`; if another transaction changed the seat first, no row is affected and JPA throws `OptimisticLockException`.
- The use case translates the exception into `SeatUnavailableException` → HTTP **409 Conflict**.
- All seats of a reservation are changed in the **same transaction**: if one fails, none is reserved (FR05).
- There is no automatic retry: losing the conflict means the seat went to someone else.

Required test (NFR02): N threads try to reserve the same seat; **exactly 1** succeeds, the others get 409.

## Alternatives considered

- **Pessimistic locking (`SELECT ... FOR UPDATE`)**: guarantees exclusion, but requests wait for each other and there is a risk of deadlock when reserving several seats in different orders.
- **Conditional UPDATE (`WHERE status = 'AVAILABLE'`)**: very efficient, but the business rule leaves the domain and goes into SQL, weakening the hexagonal architecture.
- **Partial unique constraint** (e.g., unique index on `reservation_item(showtime_seat_id)` for active reservations): good as an **extra defense** in the database; can be added later.

## Consequences

- ✅ Rule in the domain, testable without a database.
- ✅ No waiting on locks; good throughput when there is little contention for the same seat.
- ⚠️ In highly contested showtimes (premieres), many requests end in 409. This is the correct behavior, but it creates retry load.
- ⚠️ The seat status lives in the `showtime_seat` table (`catalog` module) and is changed by the `reservation` module through a catalog port.
