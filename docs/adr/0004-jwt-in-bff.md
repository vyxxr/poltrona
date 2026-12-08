# ADR 0004: Authentication with JWT issued by the BFF

- **Status:** Superseded by [ADR 0010](0010-modular-monolith-backend.md) (the JWT is now issued by the `core-api`; the BFF only validates it)
- **Date:** 2026-12-08

## Context

We need to identify the buyer for reservations, payments and tickets. The project's focus is the reservation domain, not identity.

## Decision

The **BFF** handles sign-up and login and issues a signed **JWT** (valid for 1h). The BFF validates the token and forwards the user ID to the `core-api` via an internal header (`X-User-Id`). The service trusts the BFF because it is not exposed outside the cluster (NFR17).

## Alternatives considered

- **Keycloak (OAuth2/OIDC)**: more realistic and secure, but adds a heavy component and a lot of configuration right at the start. It may replace this decision in the future.
- **Cookie-based session**: simple, but requires state or a shared store across BFF replicas.

## Consequences

- ✅ Simple to implement with Spring Security.
- ✅ Stateless BFF, horizontally scalable.
- ⚠️ No refresh token in the MVP: the user logs in again after 1h.
- ⚠️ Trust in the `X-User-Id` header depends on the service's network isolation.
