# 04. Domain

## Ubiquitous language

Code and documentation are written in **English** ([ADR 0009](adr/0009-code-in-english.md), [ADR 0018](adr/0018-documentation-in-english.md)); the application UI is in **Brazilian Portuguese**. The table below is the official dictionary between domain terms, code and the labels shown in the UI.

| Term | Code | UI label (pt-BR) | Meaning |
|---|---|---|---|
| **Movie** | `Movie` | Filme | Movie now playing, imported from TMDB (`tmdbId`), with title, synopsis, poster, runtime and age rating |
| **Cinema** | `Cinema` | Cinema | Cinema complex (e.g. "Cine Centro"), with name, city and address |
| **Room** | `Room` | Sala | A room in a cinema (e.g. "Sala 3"); defines the grid **layout** and the physical seats |
| **Seat** | `Seat` | Assento | Physical seat in a room (e.g. `F12`), with grid position and type; **has no status** |
| **Seat type** | `SeatType` | Tipo de assento | `STANDARD`, `WHEELCHAIR` or `COMPANION` |
| **Showtime** | `Showtime` | Sessão | A screening of a movie in a room, with date/time, format, audio and price (e.g. Movie X, Sala 3, 03/20 at 9 pm, 3D subtitled) |
| **Format** | `ShowtimeFormat` | Formato | `TWO_D` or `THREE_D` |
| **Audio** | `AudioType` | Áudio | `DUBBED` (dublado) or `SUBTITLED` (legendado) |
| **Showtime seat** | `ShowtimeSeat` | Assento da sessão | A seat in a specific showtime, with its own status (`AVAILABLE`, `HELD`, `SOLD`) and `version` |
| **Ticket type** | `TicketType` | Tipo de ingresso | `FULL` (full price, *inteira*) or `HALF` (half-price ticket, *meia-entrada*, 50%) |
| **Reservation item** | `ReservationItem` | Item da reserva | One seat of the reservation, with the ticket type and the computed price |
| **Reservation** | `Reservation` | Reserva | Temporary hold of 1 to 8 seats of a showtime for a buyer |
| **Hold deadline** | `expiresAt` | Prazo da reserva | When the reservation expires (creation + 10 min) |
| **Payment** | `Payment` | Pagamento | Charge for a reservation at the gateway (Stripe); maps to a PaymentIntent |
| **Authorization** | `authorize` | Autorização | The amount is held on the card but not yet charged |
| **Capture** | `capture` | Captura | Actually charging an authorized amount |
| **Ticket** | `Ticket` | Ingresso | Proof of purchase of one seat in a showtime, as a PDF, with a unique code |
| **Showtime schedule** | `ShowtimeScheduleGenerator` | Programação | Generator that creates the showtimes for the next days (development profile) |
| **Buyer** | `buyerId` / `buyerEmail` | Comprador | Whoever makes the reservation: guest or user |
| **Guest** | `Guest` | Convidado | Buyer without an account, identified by a guest token |
| **User** | `User` | Usuário | Registered person; `PENDING_VERIFICATION` (created at purchase) or `ACTIVE` (email verified and password set) |
| **Email verification** | `EmailVerificationToken` | Verificação de e-mail | Single-use token sent by email to complete the registration |

## Entities and aggregates

```mermaid
classDiagram
    class Movie {
        id
        tmdbId
        title
        synopsis
        posterPath
        runtimeMinutes
        ageRating
        inTheaters
    }
    class Cinema {
        id
        name
        city
        address
    }
    class Room {
        id
        cinemaId
        name
        gridRows
        gridColumns
    }
    class Seat {
        id
        roomId
        row
        number
        gridRow
        gridColumn
        type
    }
    class Showtime {
        id
        movieId
        roomId
        startsAt
        endsAt
        format
        audio
        price
        status
    }
    class ShowtimeSeat {
        id
        showtimeId
        seatId
        status
        version
        hold()
        release()
        sell()
    }
    class Reservation {
        id
        buyerId
        buyerEmail
        showtimeId
        status
        createdAt
        expiresAt
        totalAmount
        hold()
        confirm()
        expire()
        cancel()
    }
    class ReservationItem {
        showtimeSeatId
        ticketType
        price
    }
    class Payment {
        id
        reservationId
        provider
        externalReference
        amount
        currency
        status
        receiptUrl
    }
    class Ticket {
        id
        reservationId
        showtimeSeatId
        ticketType
        code
        pdfKey
    }
    Cinema "1" --> "*" Room
    Room "1" --> "*" Seat
    Movie "1" --> "*" Showtime
    Room "1" --> "*" Showtime
    Showtime "1" --> "*" ShowtimeSeat
    Seat "1" --> "*" ShowtimeSeat
    Reservation "1" --> "1..8" ReservationItem
    ReservationItem "*" --> "1" ShowtimeSeat
    Reservation "1" --> "*" Payment
    Reservation "1" --> "*" Ticket
```

**Aggregates (proposal):**
- **Movie**: movie data, updated by the TMDB sync ([ADR 0016](adr/0016-movie-catalog-via-tmdb.md)).
- **Room**: root with its physical seats (room layout). The layout is **immutable** once the room has showtimes.
- **Showtime**: root with its `ShowtimeSeat`s (seat map reads and per-showtime status).
- **Reservation**: root that controls the reservation lifecycle and its items (seats + ticket type).
- **Ticket**: generated after confirmation, one per item.

**Concurrency:** the status lives in `ShowtimeSeat`, protected by **optimistic locking** (`version`). See [ADR 0011](adr/0011-optimistic-locking-on-seats.md).

**Room layout:** grid of rows × columns; cells without a seat are aisles. See [ADR 0017](adr/0017-grid-based-seat-map.md).

**Event publishing:** every domain event is written to the `outbox_event` table in the same transaction and published later by the `OutboxRelay`. See [ADR 0012](adr/0012-transactional-outbox.md).

## Reservation states (`ReservationStatus`)

```mermaid
stateDiagram-v2
    [*] --> PENDING: hold
    PENDING --> CONFIRMED: payment captured
    PENDING --> EXPIRED: deadline passed
    PENDING --> CANCELLED: buyer cancels
    PENDING --> PENDING: payment declined
    CONFIRMED --> [*]
    EXPIRED --> [*]
    CANCELLED --> [*]
```

## Payment states (`PaymentStatus`)

`externalReference` = the PaymentIntent ID in Stripe. A reservation has **at most one active payment**; new attempts after a decline reuse the same PaymentIntent.

```mermaid
stateDiagram-v2
    [*] --> CREATED: PaymentIntent created
    CREATED --> DECLINED: payment_failed
    DECLINED --> CREATED: new attempt
    CREATED --> AUTHORIZED: amount_capturable_updated
    AUTHORIZED --> CAPTURED: reservation PENDING → capture
    AUTHORIZED --> CANCELLED: invalid reservation → cancel authorization
    CREATED --> CANCELLED: reservation expired/cancelled
    DECLINED --> CANCELLED: reservation expired/cancelled
    CAPTURED --> [*]
    CANCELLED --> [*]
```

## User states (`UserStatus`)

```mermaid
stateDiagram-v2
    [*] --> PENDING_VERIFICATION: email given at purchase
    [*] --> PENDING_VERIFICATION: sign-up form
    PENDING_VERIFICATION --> ACTIVE: uses verification link + sets password
```

## Showtime seat states (`ShowtimeSeatStatus`)

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE
    AVAILABLE --> HELD: reservation created
    HELD --> AVAILABLE: reservation expired/cancelled
    HELD --> SOLD: reservation confirmed
    SOLD --> [*]
```

## Business rules (invariants)

| ID | Rule |
|---|---|
| BR01 | A seat can only be reserved if it is `AVAILABLE`. |
| BR02 | A reservation has between 1 and 8 seats, all from the **same showtime**. |
| BR03 | A buyer (guest or user) has at most 1 `PENDING` reservation per showtime. |
| BR04 | A reservation expires at `createdAt + 10 minutes`. |
| BR05 | Only `PENDING` reservations **within the deadline** can start a payment or be cancelled. |
| BR06 | An overdue reservation is treated as expired **even if the expiration job has not run yet** (checked when starting the payment). |
| BR07 | State transitions are final: `CONFIRMED`, `EXPIRED` and `CANCELLED` never change again. |
| BR08 | `totalAmount` = sum of the **items'** prices. Each item's price is computed at reservation time, from the showtime price and the ticket type (BR14). |
| BR09 | Sales for a showtime close at its start time (`startsAt`): after that, no reservations are possible. |
| BR10 | The **gateway is the source of truth** on whether the payment happened within the deadline. When the deadline passes, before expiring the reservation, the system queries the gateway: if the amount **is already authorized**, it captures and confirms; if **it is not**, it cancels the payment at the gateway (which then rejects late attempts) and expires the reservation. |
| BR11 | An authorization received for a `PENDING` reservation is always captured, regardless of when the notification arrived. For an `EXPIRED`/`CANCELLED` reservation, the authorization is cancelled (no charge). |
| BR12 | The payment amount is always the reservation's `totalAmount`, computed in the backend (the frontend never sends the amount). |
| BR13 | The hold deadline is **fixed**: it is not renewed after a declined payment. The buyer can try another card in the remaining time. |
| BR14 | The price is defined **per showtime** (`Showtime.price`, full-price amount, in cents). A half-price ticket (`HALF`) costs 50% of the full price, rounded down to the cent. |
| BR15 | A reservation's seats are **immutable**. To change them, the reservation is cancelled and a new one is created (market standard). |
| BR16 | A payment cannot be started without a valid `buyerEmail`. |
| BR17 | The email given at purchase **never** authenticates anyone: it creates a `PENDING_VERIFICATION` user if none exists; if one exists, it only associates the purchase with the email. |
| BR18 | A user only becomes `ACTIVE` by using a valid verification token (single use, 72h) and setting a password. |
| BR19 | "Minhas reservas" ("My reservations") of an `ACTIVE` user includes all reservations whose `buyerEmail` is their verified email. |
| BR20 | Two showtimes in the same room cannot overlap. `endsAt` = `startsAt` + movie runtime + **20 min** (trailers and cleaning). |
| BR21 | When a showtime is created, an `AVAILABLE` `ShowtimeSeat` is created for **every** seat in the room. The room layout does not change once it has showtimes. |
| BR22 | Half-price tickets require no proof at purchase: the ticket shows "MEIA: apresentar documento na entrada" ("HALF PRICE: show ID at the entrance"). The legal per-showtime quota is out of the MVP. |
| BR23 | `WHEELCHAIR` and `COMPANION` seats can be reserved by any buyer; the seat map warns about their priority use before confirming. |
| BR24 | A showtime is only on sale if the movie is now playing (`inTheaters`) **or** if it already has tickets sold. Movies leaving theaters do not affect existing showtimes. |

## Domain events

| Event | When | Consumed by |
|---|---|---|
| `MoviesSynchronized` | TMDB sync finished | Metrics |
| `ReservationCreated` | Reservation created | Expiration scheduler (delayed SQS) |
| `ReservationExpired` | Deadline passed without payment | Metrics |
| `ReservationCancelled` | Buyer cancelled | Metrics |
| `PaymentAuthorized` | Authorization detected (webhook, frontend or expiration) | Confirmation use case (capture or cancel) |
| `PaymentDeclined` | `payment_failed` webhook | Metrics |
| `ReservationConfirmed` | Payment captured | Ticket generation, notification (SNS) |
| `TicketGenerated` | PDF saved to S3 | Metrics |
| `TicketsIssued` | All of the reservation's PDFs are ready | Email with the tickets |
| `UserRegistered` | `PENDING_VERIFICATION` user created | Verification token generation (included in the tickets email or the sign-up email) |
