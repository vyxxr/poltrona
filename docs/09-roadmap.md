# 09. Roadmap

Each phase ends with something working and demonstrable.

## Phase 0: Definition ✅ complete
- [x] Idea and scope
- [x] Main decisions (ADRs 0001–0020)
- [x] Cinema domain, TMDB catalog and seat map (ADRs 0015–0017)
- [x] Code and documentation in English (ADR 0018)
- [x] README translated into Portuguese and Spanish (ADR 0019)
- [x] Create a Stripe account (test mode)
- [x] Create a TMDB account and generate the API key
- [x] Business rules defined (BR01–BR24)
- [x] Environment: `mise.toml`, `.gitignore`, `.editorconfig`, `.env.example`

## Phase 1: Domain (hexagonal, no infrastructure) ✅ complete
- [x] Multi-module Maven project: root `pom.xml` aggregating `services/core-api` (the BFF joins in Phase 3)
- [x] Domain model with unit tests (BR01–BR09, BR14, BR20–BR23)
- [x] `RoomLayoutParser` (room layout as text → seats) with tests
- [x] Use cases and ports (the write side; read use cases come with the controllers in Phase 2)
- [x] In-memory adapters to test the use cases
- [x] ArchUnit test for the dependency rules: layers, adapters and Stripe SDK and module boundaries (rules 1, 2, 3, 4 and 6 of [05](05-architecture.md#dependency-rules-checked-by-archunit)); the outbox rule (5) comes with the outbox in Phase 4

## Phase 2: Persistence and API
- [ ] `docker-compose` with Postgres
- [ ] JPA adapter + Flyway (migrations + seed of cinemas and room layouts)
- [ ] `MovieCatalogProvider` port: TMDB adapter + fixture adapter + synchronization job (ADR 0016)
- [x] Validate the `region=BR` filter of `now_playing` with the real key (validated on 2026-12-08)
- [ ] Showtime schedule generator (`demo-schedule` profile, FR15)
- [ ] Optimistic locking on `showtime_seat` (`@Version`)
- [ ] Read use cases: movies now playing, a movie's showtimes, seat map, my reservations, reservation status
- [ ] REST controllers + Problem Details
- [ ] **Concurrency test** (NFR01/NFR02) with Testcontainers

## Phase 3: BFF + Angular
- [ ] `identity` module in the `core-api`: registration, login, JWT RS256 issuing, JWKS
- [ ] Guest checkout: guest token, email at payment, `PENDING_VERIFICATION` user, complete registration (ADR 0014)
- [ ] Per-IP rate limit in the BFF
- [ ] BFF: JWT validation, aggregation, OpenAPI
- [ ] BFF: `GET /api/showtimes/{id}/seat-map` (showtime + layout + status in one call)
- [ ] Angular: now-playing movies, movie page with showtimes, reservation with countdown, payment, my reservations
- [ ] Angular: `SeatMapComponent` in CSS Grid, with legend, full/half price, keyboard/screen reader support and zoom on mobile (ADR 0017)

## Phase 4: Asynchronous with MiniStack
- [ ] MiniStack in `docker-compose`
- [ ] `outbox_event` table + `OutboxRelay` (SKIP LOCKED, retries, cleanup)
- [ ] Idempotent consumers (deduplication by `eventId`)
- [ ] Expiration via delayed SQS + sweep job
- [ ] SNS → PDF ticket generation → S3
- [ ] MailDev in `docker-compose` + `notification` module (SMTP)
- [ ] `TicketsIssued` event → email with attached PDFs and registration link
- [ ] DLQs

## Phase 4.5: Payments with Stripe
- [ ] `PaymentGateway` port (ADR 0013) + `FakePaymentGateway` (already used since Phase 1)
- [ ] Stripe adapter: create, capture and cancel PaymentIntent with Idempotency-Key
- [ ] Webhook endpoint with signature verification and deduplication by `event.id`
- [ ] Angular: `PaymentProviderComponent` via `InjectionToken` + Stripe implementation (Payment Element)
- [ ] Tests: `stripe-mock` + signed webhook payloads + race scenarios (payment × expiration)
- [ ] Stripe CLI as an optional service in `docker-compose`

## Future: Pix
- [ ] Mercado Pago adapter (Pix) behind the same `PaymentGateway` port + ADR on refunds for late payments
- [ ] Add `refund()` and `supportsDeferredCapture()` to `PaymentGateway` (ADR 0013); left out until a provider without deferred capture needs them

## Phase 5: Docker + Kubernetes
- [ ] Multi-stage Dockerfiles
- [ ] Manifests/Helm on minikube: probes, ConfigMaps, Secrets, Ingress, HPA

## Phase 6: Terraform
- [ ] MiniStack resources (SQS, SNS, S3, log groups)
- [ ] Kubernetes resources via the `kubernetes`/`helm` providers
- [ ] `make up` brings everything up from scratch

## Phase 7: Observability
- [ ] JSON logs + correlation ID → CloudWatch Logs
- [ ] Business and technical metrics → CloudWatch Metrics
- [ ] Alarms and dashboard via Terraform

## Phase 8: Portfolio polish
- [ ] GitHub Actions (build, tests, images)
- [ ] README with diagram, app GIF and "how to run"
- [ ] Load test (k6) on the preview screening showtime, showing concurrency and HPA

## Future (post-MVP)
- Pix via Mercado Pago (see above)
- Keycloak (OAuth2/OIDC)
- Real-time map updates (SSE/WebSocket)
- Admin panel (cinemas, rooms, showtimes)
- Half-price ticket (*meia-entrada*) quota per showtime (40%)
- SVG map for rooms with curved rows and couple seats
- Documentation site (MkDocs) on GitHub Pages
