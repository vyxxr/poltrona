# ADR 0003: PostgreSQL as the main database

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The core data (seats and reservations) requires **strong consistency**: a seat cannot be reserved twice (NFR01). The data is relational (room → showtime → showtime seats → reservations → tickets).

## Decision

Use **PostgreSQL** for all `core-api` data, with migrations via **Flyway**.

## Alternatives considered

- **DynamoDB (MiniStack)**: more "AWS native", with concurrency via conditional writes. However, single-table modeling is harder, cross-item transactions are limited and emulator support is uncertain.
- **MySQL**: equivalent, but Postgres has better support for useful features (e.g., `SELECT ... FOR UPDATE SKIP LOCKED` for the expiration job).

## Consequences

- ✅ ACID transactions and constraints to enforce the invariants.
- ✅ First-class Testcontainers support.
- ⚠️ One more component to operate on Kubernetes (StatefulSet / Helm chart).
- ℹ️ DynamoDB may be adopted later for a specific use case, if it makes sense.
