# 06. Flows

## Sync movies with TMDB (FR14)

```mermaid
sequenceDiagram
    participant J as Sync job
    participant S as core-api (catalog)
    participant T as TMDB
    participant DB as PostgreSQL

    J->>S: triggers (on startup and once a day)
    S->>T: GET /3/movie/now_playing?region=BR&language=pt-BR (paginated)
    alt TMDB responds
        loop for each movie
            S->>T: GET /3/movie/{id}?append_to_response=release_dates
            S->>S: extracts runtime and age rating (BR)
        end
        S->>DB: upsert into movie (by tmdbId), inTheaters = true
        S->>DB: movies not in the list → inTheaters = false
        S->>S: MoviesSynchronized metric
    else timeout or error
        S->>S: log + metric; local catalog remains valid (NFR42)
    end
```

## Choose seats on the seat map (FR04, FR04.1)

```mermaid
sequenceDiagram
    actor C as Buyer
    participant FE as Angular (SeatMapComponent)
    participant BFF
    participant S as core-api

    C->>FE: picks movie and showtime (9 pm, Room 3)
    FE->>BFF: GET /api/showtimes/{id}/seat-map
    BFF->>S: GET /showtimes/{id} + GET /showtimes/{id}/seats
    S-->>BFF: showtime, room layout, status of each seat
    BFF-->>FE: single response (ADR 0017)
    FE->>C: draws screen, rows, aisles and legend
    C->>FE: selects F11 and F12, picks full price + half price
    loop every ~5 s while the screen is open
        FE->>BFF: GET /api/showtimes/{id}/seat-map
        FE->>FE: updates status without losing the selection;<br/>removes seats that became unavailable from the selection
    end
    C->>FE: clicks "Reservar" (Reserve) → flow below
```

## Reserve seats (FR05, FR06)

```mermaid
sequenceDiagram
    actor C as Buyer
    participant FE as Angular
    participant BFF
    participant S as core-api
    participant DB as PostgreSQL
    participant R as OutboxRelay
    participant Q as SQS reservation-expiration

    C->>FE: selects F11 (full price), F12 (half price) and clicks "Reservar" (Reserve)
    FE->>BFF: POST /api/showtimes/{id}/reservations<br/>{items: [{seatId, ticketType}]} (JWT)
    BFF->>BFF: validates JWT, extracts buyerId
    BFF->>S: POST /reservations (X-User-Id, X-Correlation-Id)
    S->>DB: BEGIN
    S->>S: showtime not started yet? (BR09)
    S->>DB: reads showtime_seat for F11, F12 (with version)
    S->>S: domain: showtimeSeat.hold() requires AVAILABLE;<br/>calculates each item's price (BR14)
    S->>DB: UPDATE showtime_seat SET status=HELD, version=version+1<br/>WHERE id=? AND version=?  (optimistic locking)
    alt some row not updated (someone else reserved first)
        S->>DB: ROLLBACK (no seat is held)
        S-->>BFF: 409 Conflict (Problem Details)
        BFF-->>FE: 409, "Assento F12 não está mais disponível" (Seat F12 is no longer available)
    else success
        S->>DB: INSERT reservation (PENDING) + reservation_item
        S->>DB: INSERT outbox_event (ReservationCreated,<br/>destination reservation-expiration, deliver_at = expiresAt)
        S->>DB: COMMIT
        S-->>BFF: 201 Created {reservationId, expiresAt}
        BFF-->>FE: 201 + data for the screen
        FE->>C: shows a 10:00 countdown
    end

    loop every ~1 s
        R->>DB: SELECT pending FOR UPDATE SKIP LOCKED
        R->>Q: sends {reservationId} with DelaySeconds = deliver_at − now
        R->>DB: sets published_at
    end
```

See [ADR 0011](adr/0011-optimistic-locking-on-seats.md) (optimistic locking) and [ADR 0012](adr/0012-transactional-outbox.md) (outbox).

## Expire reservation (FR07)

Two layers of protection:

1. **Delayed SQS message** (primary): the message arrives after 10 min. SQS allows delays of up to 15 min, so 10 min fits.
2. **Sweep job** (safety net): every minute, it expires `PENDING` reservations with `expiresAt < now`.

On top of that, rule **BR06**: at payment time, the deadline is always checked, so even if both fail, nobody pays for an overdue reservation.

```mermaid
sequenceDiagram
    participant Q as SQS reservation-expiration
    participant S as core-api
    participant DB as PostgreSQL
    participant ST as Stripe

    Q->>S: {reservationId} (after 10 min)
    S->>DB: loads reservation (FOR UPDATE)
    alt status = PENDING and deadline passed
        opt there is an active payment
            S->>ST: retrieves PaymentIntent (BR10)
            alt requires_capture (authorized in time)
                S->>ST: capture
                S->>DB: reservation → CONFIRMED (confirmation flow, does not expire)
            else not authorized yet
                S->>ST: cancel PaymentIntent<br/>(Stripe now refuses late attempts)
                S->>DB: payment → CANCELLED
            end
        end
        S->>DB: reservation → EXPIRED; seats → AVAILABLE<br/>(if not confirmed above)
        S->>S: reservations_expired++ metric
    else already CONFIRMED / CANCELLED / EXPIRED
        S->>S: ignores (idempotent)
    end
    S->>Q: delete message (ack)
```

## Pay for a reservation with Stripe (FR09, FR09.1)

See [ADR 0008](adr/0008-payments-with-stripe.md). Payment has three steps:

1. **Start:** the backend creates (or reuses) a PaymentIntent with `capture_method=manual` and returns the `client_secret`.
2. **Authorize:** the browser sends the card **directly to Stripe** through the Payment Element.
3. **Confirm:** the webhook reports that the amount is authorized; the backend decides between **capturing** and **cancelling**.

### 1 and 2: Start and authorize

```mermaid
sequenceDiagram
    actor C as Buyer
    participant FE as Angular
    participant BFF
    participant S as core-api
    participant DB as PostgreSQL
    participant ST as Stripe

    C->>FE: clicks "Pagar" (Pay)
    FE->>BFF: POST /api/reservations/{id}/payment {email} (guest)
    BFF->>S: POST /reservations/{id}/payment {email} (X-User-Id, X-User-Role)
    S->>S: saves buyerEmail; identity: creates User PENDING_VERIFICATION<br/>if the email does not exist (FR01.1), same response in both cases
    S->>DB: reservation PENDING, within deadline, owned by the buyer?
    alt an active payment already exists
        S->>DB: reuses the existing PaymentIntent
    else first payment
        S->>ST: creates PaymentIntent<br/>(totalAmount, BRL, capture_method=manual,<br/>metadata.reservationId, Idempotency-Key = reservationId)
        ST-->>S: {id: pi_..., client_secret}
        S->>DB: Payment CREATED (externalReference = pi_...)
    end
    S-->>BFF: {clientSecret}
    BFF-->>FE: {clientSecret}
    FE->>FE: mounts Payment Element (pk_test_...)
    C->>FE: enters card and confirms
    FE->>ST: stripe.confirmPayment(clientSecret) with card data
    ST-->>FE: result (may require 3D Secure)
    FE->>FE: shows "Processando..." (Processing...) and polls<br/>GET /api/reservations/{id} until the status changes
```

### 3: Confirm via webhook (manual capture)

```mermaid
sequenceDiagram
    participant ST as Stripe
    participant S as core-api
    participant DB as PostgreSQL
    participant SNS as SNS reservation-confirmed

    ST->>S: POST /webhooks/stripe<br/>payment_intent.amount_capturable_updated
    S->>S: validates Stripe-Signature
    S->>DB: event.id already processed?
    alt already processed
        S-->>ST: 200 (ignores)
    else new
        S->>DB: BEGIN; locks reservation (SELECT ... FOR UPDATE)
        alt reservation PENDING (deadline already guaranteed by the cancellation on expiration)
            S->>ST: capture PaymentIntent (Idempotency-Key)
            ST-->>S: succeeded
            S->>DB: payment CAPTURED; reservation CONFIRMED; seats SOLD;<br/>INSERT outbox_event (ReservationConfirmed); records event.id; COMMIT
            Note over S,SNS: OutboxRelay publishes ReservationConfirmed to SNS shortly after
        else reservation EXPIRED / CANCELLED
            S->>ST: cancel PaymentIntent (releases the authorization)
            S->>DB: payment CANCELLED; records event.id; COMMIT
        end
        S-->>ST: 200
    end
```

Other events:

| Webhook | Action |
|---|---|
| `payment_intent.payment_failed` | Payment → `DECLINED`; reservation stays `PENDING` and the buyer can try again |
| `payment_intent.canceled` | Payment → `CANCELLED` (confirmation of the cancellation) |
| `payment_intent.succeeded` | Final confirmation of the capture (idempotent: if already `CAPTURED`, ignored) |

> ⚠️ **Why capture before confirming in the database?** If the capture succeeds and the COMMIT fails, the webhook responds `5xx`, Stripe resends it, and the repeated capture with the same Idempotency-Key returns the same result, so the confirmation completes on the second attempt. The reverse (confirm, then capture) could leave a confirmed reservation that was never charged.

### 4: Generate tickets (FR10, FR11)

```mermaid
sequenceDiagram
    participant SNS as SNS reservation-confirmed
    participant QT as SQS ticket-generation
    participant S as core-api
    participant S3
    participant DB as PostgreSQL

    SNS->>QT: delivers ReservationConfirmed
    QT->>S: consumes message
    S->>S: generates a PDF for each ticket (with QR code)
    S->>S3: saves PDFs
    S->>DB: stores Tickets with the S3 key
    S->>DB: INSERT outbox_event (TicketsIssued → notification queue)
```

### 5: Send tickets by email (FR11, FR01.2)

```mermaid
sequenceDiagram
    participant QN as SQS notification
    participant S as core-api (notification)
    participant DB as PostgreSQL
    participant S3
    participant M as MailDev (SMTP)
    actor C as Buyer

    QN->>S: consumes TicketsIssued (idempotent by eventId)
    S->>DB: loads reservation, buyerEmail and user status
    S->>S3: reads the PDFs
    opt user PENDING_VERIFICATION
        S->>DB: creates EmailVerificationToken (hash, single use, 72h)
    end
    S->>M: sends email: summary + attached PDFs<br/>+ "Complete seu cadastro" (Complete your registration) link (if pending)
    C->>M: opens the email (MailDev UI at localhost:1080)
```

### 6: Complete registration (FR01.2)

```mermaid
sequenceDiagram
    actor C as Buyer
    participant FE as Angular
    participant BFF
    participant S as core-api (identity)

    C->>FE: clicks the email link (/complete-registration?token=...)
    FE->>C: form: name + password
    FE->>BFF: POST /api/auth/complete-registration {token, name, password}
    BFF->>S: POST /identity/verifications
    S->>S: checks token hash, validity and single use
    alt valid
        S->>S: User → ACTIVE, saves BCrypt hash, invalidates token
        S-->>BFF: 200 {accessToken}
        BFF-->>FE: 200 (user logged in)
        FE->>C: "Minhas reservas" (My reservations) with purchases made with the email
    else invalid or expired
        S-->>BFF: 410 Gone
        BFF-->>FE: "Link expirado" (Link expired) + option to resend
    end
```

### Races between payment and expiration

Stripe orders operations on the PaymentIntent: either the **authorization** happens before the **cancellation** made by expiration, or after it (and is then refused). There is no gray zone and no grace period is needed.

| Scenario | Result |
|---|---|
| Authorizes at 9:50 and the webhook arrives at 9:51 | Capture → confirmed ✅ |
| Authorizes at 9:59; expiration runs at 10:00 before the webhook | Expiration queries Stripe, sees `requires_capture`, captures → confirmed ✅ |
| Authorizes at 9:59; the webhook arrives at 10:01 | Reservation still `PENDING` → capture → confirmed ✅ |
| Tries to pay at 10:00:30 (already expired) | PaymentIntent already cancelled → Stripe refuses → **no charge** |
| Buyer closes the browser after authorizing | Webhook or expiration routine captures → confirmed ✅ |
| Duplicate webhook | `event.id` already recorded → ignored |

## Download ticket (FR13)

```mermaid
sequenceDiagram
    actor C as Buyer
    participant FE as Angular
    participant BFF
    participant S as core-api
    participant S3

    C->>FE: clicks "Baixar ingresso" (Download ticket)
    FE->>BFF: GET /api/tickets/{id}/download
    BFF->>S: GET /tickets/{id}/download-url (X-User-Id)
    S->>S: checks that the ticket belongs to the buyer
    S->>S3: generates a pre-signed URL (5 min)
    S-->>BFF: {url}
    BFF-->>FE: {url}
    FE->>S3: GET url
```
