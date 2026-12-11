-- buyer_id and showtime_id have no foreign keys: buyers and showtimes belong to other modules
-- (docs/05-architecture.md, rule 4). The same goes for reservation_item.showtime_seat_id.
CREATE TABLE reservation (
    id          UUID PRIMARY KEY,
    buyer_id    UUID        NOT NULL,
    showtime_id UUID        NOT NULL,
    status      VARCHAR(10) NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'EXPIRED', 'CANCELLED')),
    created_at  TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    CHECK (expires_at > created_at)
);

-- BR03: at most one pending reservation per buyer and showtime, even if two requests race.
CREATE UNIQUE INDEX reservation_one_pending_per_buyer_idx ON reservation (buyer_id, showtime_id)
    WHERE status = 'PENDING';

CREATE TABLE reservation_item (
    reservation_id   UUID        NOT NULL REFERENCES reservation (id),
    showtime_seat_id UUID        NOT NULL,
    ticket_type      VARCHAR(10) NOT NULL CHECK (ticket_type IN ('FULL', 'HALF')),
    price_cents      BIGINT      NOT NULL CHECK (price_cents > 0),
    PRIMARY KEY (reservation_id, showtime_seat_id)
);
