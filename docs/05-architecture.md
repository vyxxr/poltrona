# 05. Architecture

## Level 1: Context

```mermaid
flowchart LR
    buyer([Buyer])
    system[Poltrona]
    aws[(MiniStack<br/>emulated AWS)]
    stripe[Stripe<br/>test mode]
    tmdb[TMDB<br/>movies now playing]

    buyer -- "browses, reserves" --> system
    system -- "syncs movies<br/>(once a day)" --> tmdb
    buyer -. "posters (image CDN)" .-> tmdb
    buyer -- "card data<br/>(Stripe.js)" --> stripe
    system -- "creates, captures and cancels<br/>PaymentIntents" --> stripe
    stripe -- webhooks --> system
    system -- "queues, topics, files,<br/>logs and metrics" --> aws
```

## Level 2: Containers

```mermaid
flowchart TB
    user([Buyer / browser])

    subgraph cluster [Kubernetes - minikube]
        spa[Frontend<br/>Angular + nginx]
        bff[BFF<br/>Spring Boot]
        svc[core-api<br/>Spring Boot, hexagonal]
        db[(PostgreSQL)]
    end

    subgraph ministack [MiniStack]
        sqsExp[[SQS<br/>reservation-expiration]]
        sns[[SNS<br/>reservation-confirmed]]
        sqsTicket[[SQS<br/>ticket-generation]]
        sqsNotif[[SQS<br/>notification]]
        s3[(S3<br/>tickets)]
        cw[CloudWatch<br/>Logs / Metrics / Alarms]
    end

    stripe[Stripe API]
    tmdb[TMDB API]
    mail[MailDev<br/>SMTP + web UI]

    user -- HTTPS --> spa
    user -- "REST/JSON + JWT" --> bff
    user -- "card (Payment Element)" --> stripe
    bff -- "internal REST" --> svc
    svc -- "PaymentIntents (HTTPS)" --> stripe
    stripe -- "webhook /webhooks/stripe" --> svc
    svc -- JDBC --> db
    svc -- "now_playing (HTTPS)" --> tmdb
    svc -- "message with 10 min delay" --> sqsExp
    sqsExp -- consumes --> svc
    svc -- publishes --> sns
    sns --> sqsTicket
    sqsTicket -- consumes --> svc
    svc -- "saves PDF" --> s3
    svc -- "TicketsIssued (outbox)" --> sqsNotif
    sqsNotif -- consumes --> svc
    svc -- "email with PDFs (SMTP)" --> mail
    user -. "reads emails (UI)" .-> mail
    bff -. "logs and metrics" .-> cw
    svc -. "logs and metrics" .-> cw
```

| Container | Responsibility |
|---|---|
| **Frontend (Angular)** | SPA: movies now playing, showtimes, **seat map** ([ADR 0017](adr/0017-grid-based-seat-map.md)), reservation countdown, payment, user area |
| **BFF** | JWT validation (public key), data aggregation for the screens, error translation, rate limiting. **No database and no business rules.** |
| **core-api** | **The whole backend**: modular monolith with the `identity`, `catalog`, `reservation`, `payment`, `ticket` and `notification` modules ([ADR 0010](adr/0010-modular-monolith-backend.md)). Issues the JWT. Not exposed outside the cluster, except for the Stripe webhook route. |
| **Stripe** (external) | Processes cards; reports the result via webhook. Locally, webhooks arrive through the **Stripe CLI**. |
| **TMDB** (external) | Source of the movies now playing; queried only by the sync job ([ADR 0016](adr/0016-movie-catalog-via-tmdb.md)) |
| **PostgreSQL** | Persistence of movies, cinemas, rooms, showtimes, seats, reservations, payments, tickets and users |
| **MiniStack** | Emulates SQS, SNS, S3 and CloudWatch |
| **MailDev** | Development SMTP server with a web UI; receives the ticket and verification emails ([ADR 0014](adr/0014-guest-checkout.md)) |

### Authentication

The `identity` module of `core-api` stores the users and **issues the JWT** (RS256). The BFF only **validates** the token with the public key ([ADR 0010](adr/0010-modular-monolith-backend.md)).

There are two kinds of token, validated the same way by the BFF:

| Token | When | Claims | Validity |
|---|---|---|---|
| **Guest** | A visitor starts a purchase without a token (`POST /api/auth/guest`) | `sub = guestId`, `role = GUEST` | 2h |
| **User** | Login of an `ACTIVE` user | `sub = userId`, `role = USER`, `name` | 1h |

Guest ([ADR 0014](adr/0014-guest-checkout.md)):

```mermaid
sequenceDiagram
    participant FE as Angular
    participant BFF
    participant S as core-api (identity)

    FE->>BFF: POST /api/auth/guest
    BFF->>BFF: rate limit per IP
    BFF->>S: POST /identity/guests
    S->>S: creates Guest, signs JWT (role = GUEST, exp = 2h)
    S-->>BFF: {accessToken, expiresIn}
    BFF-->>FE: {accessToken, expiresIn}
```

User:

```mermaid
sequenceDiagram
    participant FE as Angular
    participant BFF
    participant S as core-api (identity)

    Note over BFF,S: on startup, the BFF fetches the public key<br/>GET /identity/.well-known/jwks.json
    FE->>BFF: POST /api/auth/login {email, password}
    BFF->>S: POST /identity/login
    S->>S: looks up user, compares BCrypt hash
    alt valid credentials
        S->>S: signs JWT with the private key (sub = userId, exp = 1h)
        S-->>BFF: 200 {accessToken, expiresIn}
        BFF-->>FE: 200 {accessToken, expiresIn}
    else invalid
        S-->>BFF: 401
        BFF-->>FE: 401 "E-mail ou senha inválidos" (invalid email or password)
    end
    Note over FE,S: following requests: Authorization: Bearer <token><br/>BFF validates with the public key and forwards X-User-Id to core-api
```

## Why a BFF?

- Angular makes **one call per screen** and the BFF aggregates whatever is needed (e.g. showtime + room layout + seat status + the user's pending reservation).
- It concentrates **edge security** (JWT, CORS, rate limiting), keeping the domain service simple.
- It lets the backend split into several services in the future **without changing the frontend**.

## Level 3: Hexagonal architecture of `core-api`

```mermaid
flowchart LR
    subgraph in [Inbound adapters]
        rest[REST Controllers]
        webhook[Stripe webhook]
        sqsIn[SQS consumers]
        sched[Scheduled jobs<br/>expiration sweep]
    end

    subgraph core [Core]
        subgraph app [application]
            portsIn((Inbound ports<br/>use cases))
            portsOut((Outbound ports))
        end
        domain[domain<br/>entities, rules,<br/>domain events]
    end

    subgraph out [Outbound adapters]
        jpa[Persistence<br/>JPA/Postgres]
        sqsOut[Outbox<br/>writes to the outbox_event table]
        s3out[S3 storage]
        pdf[PDF generator]
        pay[PaymentGateway<br/>Stripe / fake]
    end

    rest --> portsIn
    webhook --> portsIn
    sqsIn --> portsIn
    sched --> portsIn
    portsIn --> domain
    portsIn --> portsOut
    portsOut -. implemented by .-> jpa
    portsOut -. implemented by .-> sqsOut
    portsOut -. implemented by .-> s3out
    portsOut -. implemented by .-> pdf
    portsOut -. implemented by .-> pay
```

### Package structure (proposal)

Modular monolith ([ADR 0010](adr/0010-modular-monolith-backend.md)): first by **module**, then by **hexagonal layer**. The `core-api` is a single Maven module; modules and layers are packages, and their boundaries are checked by ArchUnit, not by Maven.

```
com.poltrona
├── identity/                # users, guests, email verification, JWT issuing (RS256), JWKS
├── catalog/                 # Movie, Cinema, Room, Seat, Showtime, ShowtimeSeat, RoomLayoutParser, SeatUnavailableException
│   └── adapter/out/movies/
│       ├── tmdb/            # TmdbMovieCatalogProvider (ADR 0016)
│       └── fixture/         # FixtureMovieCatalogProvider (no key, tests)
├── reservation/             # Reservation, expiration
│   ├── domain/              # Plain Java: no Spring, no JPA, no AWS SDK
│   │   ├── model/           # Reservation, ReservationStatus...
│   │   ├── event/           # ReservationCreated, ReservationConfirmed...
│   │   └── exception/       # reservation rule violations
│   ├── application/
│   │   ├── port/in/         # CreateReservationUseCase, ExpireReservationUseCase...
│   │   ├── port/out/        # ReservationRepository, SeatHoldPort, EventPublisher...
│   │   └── service/         # use case implementations
│   └── adapter/
│       ├── in/web/          # REST controllers + DTOs
│       ├── in/messaging/    # SQS listeners
│       ├── in/scheduler/    # expiration sweep
│       └── out/persistence/ # JPA entities + mappers + repositories
├── payment/
│   └── adapter/
│       ├── in/webhook/      # one adapter per provider: /webhooks/{provider} → PaymentNotification
│       └── out/gateway/
│           ├── stripe/      # StripePaymentGateway (stripe-java)
│           └── fake/        # FakePaymentGateway (fake-payment profile, tests)
├── ticket/                  # PDF generation, S3, download
├── notification/            # emails (SMTP): tickets, registration verification
└── shared/
    ├── domain/              # Money and other value types used by several modules
    └── outbox/              # OutboxEvent, OutboxRelay (publishes to SQS/SNS)
```

Every module repeats the same `domain` / `application` / `adapter` structure.

### Dependency rules (checked by ArchUnit)

1. `domain` depends on no other package and no framework.
2. `application` depends only on `domain`.
3. `adapter` depends on `application` (ports) and `domain`; adapters do not depend on each other.
4. A module only accesses another through its **public ports** (`application.port.in`) or through **events** (`domain.event`), never through its internal classes or tables. `shared` is open to every module.
5. No use case publishes directly to SQS/SNS: everything goes through the `EventPublisher` port, implemented by the Outbox.
6. Only the Stripe adapter may depend on `com.stripe..`; domain and use cases depend on no payment SDK.

### Concurrency and messaging

- **Seats:** optimistic locking (`@Version`) on the `showtime_seat` table ([ADR 0011](adr/0011-optimistic-locking-on-seats.md)).
- **Movie catalog:** `MovieCatalogProvider` port with TMDB and fixture adapters; the site reads only the local database ([ADR 0016](adr/0016-movie-catalog-via-tmdb.md)).
- **Events:** Transactional Outbox ([ADR 0012](adr/0012-transactional-outbox.md)). The `OutboxRelay` is a job that publishes pending events to SQS/SNS.
- **Payments:** `PaymentGateway` port with interchangeable adapters (Stripe, fake, future ones), selected by configuration (`payment.gateway`) via dependency injection. Webhooks at `/webhooks/{provider}`, translated into a single use case ([ADR 0013](adr/0013-replaceable-payment-gateway.md)).

## Communication

| From → To | Type | Protocol |
|---|---|---|
| Angular → BFF | Synchronous | REST/JSON, JWT in the `Authorization` header |
| BFF → core-api | Synchronous | Internal REST/JSON; the BFF forwards the authenticated user ID and the correlation ID in headers |
| core-api → SQS/SNS | Asynchronous | AWS SDK v2 (MiniStack endpoint) |
| core-api → Postgres | Synchronous | JDBC/JPA |
| core-api → Stripe | Synchronous | HTTPS via `stripe-java`, with Idempotency-Key |
| Stripe → core-api | Asynchronous | Signed HTTPS webhook (`Stripe-Signature`) |
| core-api → TMDB | Synchronous (job) | HTTPS REST, key in the `Authorization` header, with timeout |
| Browser → TMDB | Synchronous | Poster images from the `image.tmdb.org` CDN |
| Browser → Stripe | Synchronous | Stripe.js / Payment Element with `client_secret` |

## Related decisions

See [ADRs](adr/).
