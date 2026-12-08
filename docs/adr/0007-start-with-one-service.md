# ADR 0007: Start with a single domain service

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The domain could be split into `catalog-service` (movies, rooms, showtimes and seats) and `reservation-service` (reservations, payments and tickets). Splitting early requires defining contracts, dealing with consistency across services and duplicating infrastructure before the domain is mature.

## Decision

Start with **a single backend service, the `core-api`**, hexagonal, internally organized by modules (catalog, reservation, ticket), plus the BFF.

## Alternatives considered

- **Two services from the start**: more realistic, but greatly increases the initial effort and creates possibly wrong boundaries.

## Consequences

- ✅ Faster delivery of value, with a lower risk of the project being abandoned.
- ✅ Boundaries discovered with working code, not guessed.
- ⚠️ A future split will require refactoring; the hexagonal architecture and internal modularization reduce this cost.
