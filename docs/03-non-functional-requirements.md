# 03. Non-functional requirements

The values are targets for the local environment (minikube) and serve to guide tests and decisions, not as a real SLA.

## Consistency and concurrency

| ID | Requirement |
|---|---|
| **NFR01** | **A seat can never be sold or held for two active reservations at the same time**, even under simultaneous requests. This is the most important rule of the system. |
| NFR02 | There must be an automated **concurrency test**: N threads try to reserve the same seat and exactly 1 must succeed. Mechanism: optimistic locking ([ADR 0011](adr/0011-optimistic-locking-on-seats.md)). |
| NFR03 | Payment operations, webhooks and message consumers must be **idempotent**. |
| NFR03.2 | No domain event may be lost between the database commit and publication: the **Transactional Outbox** is mandatory ([ADR 0012](adr/0012-transactional-outbox.md)). |
| NFR03.1 | **No buyer is charged for a reservation that was not confirmed.** Races between payment and expiration are resolved with manual capture (see [ADR 0008](adr/0008-payments-with-stripe.md)). |

## Performance

| ID | Requirement |
|---|---|
| NFR04 | Seat map query: **p95 < 300 ms** (room with up to 500 seats). |
| NFR05 | Reservation creation: **p95 < 500 ms**. |
| NFR06 | An expired reservation must have its seats released **within 1 minute** after the deadline. |
| NFR07 | Ticket available for download **within 30 seconds** after confirmation. |

## Availability and resilience

| ID | Requirement |
|---|---|
| NFR08 | Services expose *health checks* (liveness/readiness) used by Kubernetes. |
| NFR09 | *Graceful shutdown*: in-flight requests finish before the pod stops. |
| NFR10 | Messages that fail repeatedly go to a **DLQ** (*dead-letter queue*) and raise an alarm. |
| NFR11 | A ticket generation failure does **not** undo the purchase; the ticket is generated on a new attempt. |
| NFR42 | **TMDB** unavailability does not affect listings, showtimes or sales: the site only reads the local catalog; synchronization has a timeout and is retried in the next cycle. |
| NFR11.1 | Calls to Stripe have a **timeout** (e.g. 5 s) and retries with an Idempotency-Key; Stripe unavailability does not bring down the rest of the system (circuit breaker). |

## Scalability

| ID | Requirement |
|---|---|
| NFR12 | The BFF and the service are **stateless** and can run with multiple replicas. |
| NFR13 | The service scales horizontally via **HPA** based on CPU. |
| NFR14 | Reservation expiration works correctly with multiple replicas (no duplicate processing with side effects). |

## Security

| ID | Requirement |
|---|---|
| NFR15 | Authentication via **JWT RS256** issued by the `core-api` (`identity` module) and validated by the BFF with the public key. Validity: 1h for users, 2h for guests (`role = GUEST`). |
| NFR16 | Passwords hashed with **BCrypt**. |
| NFR17 | The `core-api` is **not exposed** outside the cluster; only the BFF receives external traffic. **Exception:** the `/webhooks/stripe` route, protected by signature verification. |
| NFR18 | No secrets committed to the repository; secrets via environment variables / Kubernetes Secrets. |
| NFR19 | Input validation on all APIs; errors in **RFC 9457 (Problem Details)** format. |
| NFR20 | A user can only access their own reservations and tickets. |
| NFR38 | **Per-IP rate limit** in the BFF for guest token creation (e.g. 10/h) and reservation creation (e.g. 20/h); excess → `429 Too Many Requests`. |
| NFR39 | No API response reveals whether an email is registered (protection against *account enumeration*). |
| NFR40 | Email verification tokens: random (≥ 256 bits), **single-use**, stored as a **hash**, valid for 72h. |
| NFR33 | Card data **never** goes through the backend nor appears in logs (the Payment Element sends it directly to Stripe). |
| NFR34 | Stripe webhooks are only accepted with a **valid signature** and a recent timestamp (replay protection). |
| NFR35 | The application **does not start** with a Stripe live key (`sk_live_`); test mode only. |
| NFR36 | `STRIPE_SECRET_KEY` and `STRIPE_WEBHOOK_SECRET` only exist in environment variables/Secrets; the publishable key (`pk_test_`) may go to the frontend. |
| NFR43 | `TMDB_API_KEY` lives only in the `core-api` (Secret); the frontend never calls the TMDB API, it only loads posters from the image CDN. |

## Observability

| ID | Requirement |
|---|---|
| NFR21 | Structured **JSON** logs, sent to **CloudWatch Logs**. |
| NFR22 | **Correlation ID** propagated: Angular → BFF → service → messages. |
| NFR23 | Business and technical metrics published to **CloudWatch Metrics** (see [08](08-observability.md)). |
| NFR24 | **CloudWatch Alarms** for DLQs with messages, error rate and expiration queue backlog. |

## Maintainability and quality

| ID | Requirement |
|---|---|
| NFR25 | Hexagonal architecture rules are verified by **ArchUnit** (the domain does not depend on Spring or adapters). |
| NFR26 | Test coverage of **≥ 80% in the domain and use cases**. |
| NFR27 | Integration tests with **Testcontainers** (Postgres, MiniStack). |
| NFR28 | CI pipeline (GitHub Actions) with build, tests and image builds on every PR. |
| NFR29 | API documented with **OpenAPI** (Swagger UI in the BFF). |
| NFR41 | The seat map follows **WCAG 2.1 AA**: keyboard navigation (arrow keys), `aria-label` on each seat, adequate contrast and status indicated by an icon in addition to color ([ADR 0017](adr/0017-grid-based-seat-map.md)). |
| NFR37 | Changing or adding a payment gateway **does not change** the domain or use cases: only a new adapter (backend), a new component (frontend) and configuration ([ADR 0013](adr/0013-replaceable-payment-gateway.md)). |

## Portability and environment

| ID | Requirement |
|---|---|
| NFR30 | The whole system runs **locally, without an AWS account**. Without Stripe keys, it runs with the **fake payment gateway**; without a TMDB key, with the **fixed movie list**. |
| NFR31 | The development environment starts with **a single command** (e.g. `make up`). |
| NFR32 | All infrastructure is provisioned via **Terraform**, with no manual steps. |
