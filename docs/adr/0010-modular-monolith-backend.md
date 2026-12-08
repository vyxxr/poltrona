# ADR 0010: `core-api` as a modular monolith, with identity and JWT issuing

- **Status:** Accepted
- **Date:** 2026-12-08
- **Supersedes:** [ADR 0004](0004-jwt-in-bff.md) · **Complements:** [ADR 0007](0007-start-with-one-service.md)

## Context

Per ADR 0007, there is a single backend service besides the BFF. It was still undefined:
- where the **users** live (sign-up, credentials);
- **who issues** the JWT.

The BFF must not have a database or business rules: it validates the request and aggregates data for the frontend. The original name `reservation-service` also gave the wrong idea that the service only handled reservations.

## Decision

1. The backend service is now called **`core-api`**: it is **the backend as a whole**.
2. The `core-api` is a **modular monolith**. Each module has its own hexagonal structure and its own tables:

| Module | Code | Responsibility |
|---|---|---|
| Identity | `identity` | Users, guests, email verification, credentials (BCrypt), **JWT issuing** |
| Catalog | `catalog` | Movies (synchronized with TMDB), cinemas, rooms, seats, showtimes |
| Reservation | `reservation` | Reservations, deadlines, expiration |
| Payment | `payment` | Gateway integration (Stripe/fake), webhooks |
| Ticket | `ticket` | PDF generation, storage, download |
| Notification | `notification` | Sending emails via SMTP (tickets, sign-up verification) |
| Shared | `shared` | Outbox, base domain events, utilities |

3. **The `core-api` issues the JWT**; the BFF only forwards the login and **validates** the token:
   - The token is signed with **RS256** (asymmetric key). The `core-api` holds the **private key**; the BFF only knows the **public key**, obtained from `GET /identity/.well-known/jwks.json`.
   - Claims: `sub` = userId, `name`, `exp` = 1h.
   - The BFF validates the token and forwards the user ID (`X-User-Id`) and the correlation ID to the `core-api`.

Flow:
1. Frontend → BFF: `POST /api/auth/login {email, password}`
2. BFF → `core-api`: `POST /identity/login`
3. `core-api` checks the BCrypt hash and returns `{accessToken, expiresIn}`; the BFF forwards it to the frontend.
4. Subsequent requests: `Authorization: Bearer <token>`, validated by the BFF with the public key.

Modules communicate through **public interfaces** (ports) or **domain events**, never accessing each other's tables or internal classes. This is checked with ArchUnit ([ADR 0020](0020-spring-boot-4-and-archunit.md)).

## Alternatives considered

- **Users in the BFF**: the BFF would gain a database and business rules, losing its role as a thin layer.
- **Backend checks credentials, BFF issues the JWT** (original ADR 0004): splits the identity responsibility between two components with no real gain.
- **Separate identity service / Keycloak**: more correct in the long run, but it is one more deployment right at the start. The `identity` module may become one of these in the future.
- **Monolith without modules**: faster at first, but the coupling between areas would make a future split into services harder.
- **HS256 (symmetric key)**: simpler, but the BFF would hold the secret and could also issue tokens.

## Consequences

- ✅ All identity in one place; BFF with no database and no business rules.
- ✅ With RS256, the BFF validates but cannot issue tokens.
- ✅ Clear boundaries: each module can become a microservice in the future with little refactoring.
- ✅ A single deployment and a single database at first.
- ⚠️ No refresh token in the MVP: the user logs in again after 1h.
- ⚠️ Trust in the `X-User-Id` header depends on the `core-api`'s network isolation (NFR17).
- ⚠️ Discipline (and architecture tests) is needed to keep modules from coupling.
