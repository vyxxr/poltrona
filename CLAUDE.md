# CLAUDE.md

Poltrona: movie ticketing with temporary seat holds. Study/portfolio project. See [README.md](README.md) for the pitch and [docs/](docs/README.md) for everything else. Don't duplicate the docs here: read the relevant file instead.

## Current state

The [roadmap](docs/09-roadmap.md) is the source of truth for progress: the current phase is the first one with unchecked items. Read it before starting work so changes fit that phase, and tick items off in the same commit that completes them.

**In progress: the `MovieCatalogProvider` item (Phase 2, ADR 0016).** It is split into steps, one commit each. Remove this block when the item is ticked.

- [x] 1. `Movie` domain model.
- [ ] 2. `MovieCatalogProvider` out port (`nowPlaying()` returning `MovieDetails`), `MovieRepository` (`findByTmdbId`, `findInTheaters`, `save`) and `SyncMoviesUseCase`. The use case upserts by `tmdbId` with `refresh` / `nowPlaying`, and calls `leaveTheaters` on in-theater movies missing from the list (BR24). Provider failures propagate, and the job logs them. Tested with fakes.
- [ ] 3. JPA adapter for `MovieRepository` (the `movie` table is in V1).
- [ ] 4. Fixture adapter (JSON), used when there is no `TMDB_API_KEY`.
- [ ] 5. TMDB adapter.
- [ ] 6. Sync job at startup and once a day. This step ticks the roadmap item.

## How we work

The goal of this project is learning. The owner follows every step of development, so the code must be easy for a human to read, understand and maintain.

- **Small steps.** Do one thing at a time and stop for review before the next. Don't implement ahead of what was asked or of the current phase.
- **Review before committing.** The owner analyzes and understands every implementation before it is committed. After each change, run the tests, leave it uncommitted, explain what changed and why, and wait. Commit only when the owner asks.
- **Explain the why.** When introducing a pattern, library or non-obvious choice, say briefly why, linking the ADR when there is one.
- **Atomic commits.** One logical change per commit, with few files. The code builds and tests pass at every commit. Don't mix refactoring, formatting and behavior changes.
- **Commit with the `conventional-commit` skill.** Every commit in this repo is made through it (Conventional Commits format), never with a hand-written `git commit`.
- **Simple over clever.** No abstractions, layers, generics or config "for later". Add complexity only when a requirement or ADR calls for it.
- **Readable code first.** Clear names and small methods instead of comments.
- **Few comments.** Only where the logic is genuinely complex or the reason isn't visible in the code (e.g., a race condition, a business rule ID). Keep them short and direct. No comments that restate the code.

## Where to look

| Need | File |
|---|---|
| Requirements (`FR`, `NFR`) | [02](docs/02-functional-requirements.md), [03](docs/03-non-functional-requirements.md) |
| Domain terms, business rules (`BR`), states, pt-BR UI labels | [04-domain.md](docs/04-domain.md) |
| Modules, package structure, dependency rules | [05-architecture.md](docs/05-architecture.md) |
| Reserve / pay / expire sequences | [06-flows.md](docs/06-flows.md) |
| Docker, minikube, MiniStack, Terraform | [07-infrastructure.md](docs/07-infrastructure.md) |
| Why something is the way it is | [docs/adr/](docs/adr/) |

## Rules

**Language**
- Code, comments, commits, docs and ADRs are in English (ADR 0009, 0018).
- Text shown to end users (UI, API error messages) is in Brazilian Portuguese. Take labels from the glossary in [04-domain.md](docs/04-domain.md); add new ones there.
- Use the domain names from the glossary: `Showtime` (not `Session`), `ShowtimeSeat`, `Room`, `TicketType.HALF` (*meia-entrada*).
- `README.md` has translations in `README.pt-BR.md` and `README.es.md`: when the README changes, update all three in the same commit (ADR 0019). The rest of `docs/` is English only.

**Architecture** (`core-api`, ADR 0001, 0010, 0020)
- `core-api` and BFF: Spring Boot 4.2.0 on Java 21.
- Modular monolith under `com.poltrona`: `identity`, `catalog`, `reservation`, `payment`, `ticket`, `notification`, `shared`. Each module has `domain` / `application` / `adapter`.
- `domain` is plain Java: no Spring, JPA, AWS SDK or Stripe. `application` depends only on `domain`. Adapters don't depend on each other.
- Modules talk only through public ports or domain events, never through each other's internal classes or tables.
- These rules are enforced by ArchUnit tests (not Spring Modulith); don't weaken the test to make code compile.
- The BFF has no database and no business rules: it validates the JWT (RS256, public key via JWKS), rate-limits and aggregates.

**Invariants that are easy to break**
- Seat holds use optimistic locking on `ShowtimeSeat.version`. The "only hold if `AVAILABLE`" rule lives in the domain, not in SQL. Conflict → `SeatUnavailableException` → 409, no retry (ADR 0011).
- Never publish to SQS/SNS directly: go through the `EventPublisher` port (Transactional Outbox, ADR 0012). Consumers must be idempotent by `eventId`.
- Payments go through the `PaymentGateway` port with the system's own types. Only the Stripe adapter may import `com.stripe..` (ADR 0013).
- Never trust the frontend to confirm a payment; always check the gateway. Stripe is the source of truth for the deadline (ADR 0008).
- Reject `sk_live_` keys. Card data never touches the backend.
- The site never calls TMDB on a request path; it reads the local `movie` table (ADR 0016).

**External services are optional**
- No Stripe key → `PAYMENT_GATEWAY=fake`. No `TMDB_API_KEY` → fixture movie catalog. Keep both paths working; tests use the fakes.
- Nothing runs on real AWS: MiniStack emulates SQS/SNS/S3/CloudWatch, MailDev catches email.

**Decisions**
- A new architectural decision, or a change to an accepted one, becomes an ADR from [the template](docs/adr/0000-template.md). Don't edit an accepted ADR's decision; supersede it and update the old one's status.
- Items marked **❓ Open** in the docs still need a decision: ask instead of picking one silently.
- Reference requirement IDs (`FR05`, `BR03`) in tests, commits and PRs when relevant.

## Environment

- Tool versions are pinned in `mise.toml`: run `mise install`. `mise` also loads `.env`.
- Copy `.env.example` to `.env`. Never commit `.env`, keys or `*.tfstate`.
- Formatting follows `.editorconfig` (2 spaces, 4 for Java/XML/SQL).

## Commands

Run from the repository root (`mise` puts the pinned Java and Maven on the `PATH`):

```bash
mvn verify                                  # build and run all tests
mvn -pl services/core-api test              # core-api tests only
mvn -pl services/core-api test -Dtest=ArchitectureTest   # architecture rules only
```

<!-- TODO: Angular, docker-compose and minikube commands as those phases start. -->
