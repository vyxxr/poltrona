# ADR 0015: Cinema-focused domain

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The original domain was generic ("event with assigned seating"), with `Event`, `Venue` and `Section`. That left the product vague (concert? theater?) and had a contradiction: the "Pista" (general admission floor) example is a section **without** assigned seats, which the model does not support.

Cinema is the case where **every ticket has an assigned seat**, the room has a fixed map and the same product (a movie) is sold across many showtimes. There is also a free, public source for the movie catalog ([ADR 0016](0016-movie-catalog-via-tmdb.md)).

## Decision

The system sells **movie tickets**. The model becomes:

| Before | After | Code |
|---|---|---|
| Event | **Movie** + **Showtime** | `Movie`, `Showtime` |
| Venue | **Cinema** → **Room** | `Cinema`, `Room` |
| Section (with price) | Removed; the price belongs to the **showtime** | `Showtime.price` |
| Event seat | Room's **physical seat** + **showtime seat** (with status) | `Seat`, `ShowtimeSeat` |
| — | **Ticket type**: full price or half price | `TicketType` (`FULL`, `HALF`) |

- `Seat` is the physical place (`F12`), with a grid position and a type (`STANDARD`, `WHEELCHAIR`, `COMPANION`). It has no status.
- `ShowtimeSeat` is the seat **in a specific showtime**: it has `status` and `version`, and it is what receives optimistic locking ([ADR 0011](0011-optimistic-locking-on-seats.md)). The rows are created together with the showtime, one per seat in the room.
- In Portuguese the showtime is called *sessão*; the code uses `Showtime` so it is not confused with an HTTP session.
- A half-price ticket (*meia-entrada*) costs 50% of the full price. The system only records the type; the document is checked at the cinema entrance.
- Cinemas and rooms come from the *seed*; showtimes are created by a **showtime schedule generator** (development profile), since there is no admin panel.

## Alternatives considered

- **Keep the generic domain**: leaves the product vague and keeps the contradiction of sections without seats.
- **Concerts/theater with sections**: would require modeling tickets by quantity (general admission) in addition to assigned seating, with no gain for the project's goal.
- **Seat status directly on `Seat`**: does not work, because the same seat is sold in several showtimes.

## Consequences

- ✅ A concrete product that is easy to demo; real catalog via TMDB.
- ✅ Clear separation between the physical room (layout) and availability per showtime.
- ✅ Interesting, Brazil-specific business rules (half-price tickets).
- ⚠️ Less contention for seats than a big concert. To demonstrate concurrency, the seed includes a **premiere showtime** and the load test (k6) targets it.
- ⚠️ Many rows in `showtime_seat` (showtimes × seats). For the project's volume, Postgres handles it easily; old showtimes can be archived.
