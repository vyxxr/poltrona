# ADR 0017: Seat map drawn from a grid layout

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

The buyer picks seats on a **drawing of the room**: screen at the front, rows, aisles, wheelchair spaces and the status of each seat in that showtime. Each room has a different shape, so the drawing cannot be hardcoded in the frontend. We need to decide:

- how the room layout is **described and stored**;
- how Angular **draws** the map.

## Decision

### Layout: grid of rows × columns

- Each `Room` has `gridRows` and `gridColumns`. Each `Seat` occupies one cell (`gridRow`, `gridColumn`) and has a row label (`row = "F"`), a number (`number = 12`) and a type (`STANDARD`, `WHEELCHAIR`, `COMPANION`).
- Cells without a seat are **aisles or empty space**. The screen is always above row 1.
- In the seed, each room is written as **text**, parsed by a `RoomLayoutParser` in the domain:

```
# Room 1 — screen at the top
A  SSSS_SSSSSSSS_SSSS
B  SSSS_SSSSSSSS_SSSS
C  SSSS_SSSSSSSS_SSSS
...
J  WC___SSSSSSSS___CW
```

`S` = standard seat, `W` = wheelchair, `C` = companion, `_` = aisle. Numbering goes from left to right, skipping aisles.

### API

`GET /api/showtimes/{id}/seat-map` (BFF) returns the room and the status of each seat **in that showtime** in a single response:

```json
{
  "showtime": { "id": "...", "movieTitle": "...", "startsAt": "...", "format": "TWO_D", "audio": "SUBTITLED", "price": 3600, "halfPrice": 1800 },
  "room": { "name": "Sala 1", "gridRows": 10, "gridColumns": 18 },
  "seats": [
    { "id": "...", "label": "F12", "row": "F", "number": 12, "gridRow": 6, "gridColumn": 13, "type": "STANDARD", "status": "AVAILABLE" }
  ]
}
```

### Drawing in Angular: CSS Grid with `<button>`

- A `SeatMapComponent` builds a **CSS Grid** with `gridColumns` columns; each seat is a `<button>` placed with `grid-row`/`grid-column`.
- Color and icon by status (available, selected, held, sold) and by type (wheelchair, companion), with a **legend**. Color is never the only cue: unavailable seats are disabled and have an icon.
- Accessibility: full `aria-label` ("Fileira F, assento 12, disponível", i.e. "Row F, seat 12, available"), `aria-pressed` for selected seats and arrow-key navigation between seats (*roving tabindex*).
- Mobile: the map sits in a container with its own horizontal scroll and zoom buttons; the page itself does not scroll horizontally.
- Status is refreshed by *polling* (FR04) without losing the local selection; if a selected seat becomes unavailable, it is removed from the selection with a notice.

## Alternatives considered

- **SVG**: allows curved rows and free-form shapes, but accessibility and focus have to be built by hand. Kept as a future option if we want curved rooms.
- **Canvas**: good for tens of thousands of seats (stadiums), but no native accessibility; a cinema room has at most ~500 seats.
- **Off-the-shelf seat map service (seats.io)**: paid, external, and removes exactly the interesting frontend part from the project.
- **Free coordinates (x, y in pixels)**: more flexible, but hard to write in the seed and to make responsive.

## Consequences

- ✅ Layout that is simple to write (text in the seed) and to test (parser with unit tests).
- ✅ Accessible by keyboard and screen reader without libraries.
- ✅ One call per screen, as the BFF intends.
- ⚠️ Only "rectangular" rooms with aisles; curved or staggered rows are out.
- ⚠️ Couple seats (*namoradeira*, taking two cells) are out of the MVP.
