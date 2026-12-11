CREATE TABLE movie (
    id              UUID PRIMARY KEY,
    tmdb_id         BIGINT       NOT NULL UNIQUE,
    title           VARCHAR(255) NOT NULL,
    synopsis        TEXT,
    poster_path     VARCHAR(255),
    runtime_minutes INTEGER      NOT NULL CHECK (runtime_minutes > 0),
    age_rating      VARCHAR(10),
    in_theaters     BOOLEAN      NOT NULL
);

CREATE TABLE cinema (
    id      UUID PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,
    city    VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL
);

CREATE TABLE room (
    id           UUID PRIMARY KEY,
    cinema_id    UUID        NOT NULL REFERENCES cinema (id),
    name         VARCHAR(50) NOT NULL,
    grid_rows    INTEGER     NOT NULL CHECK (grid_rows > 0),
    grid_columns INTEGER     NOT NULL CHECK (grid_columns > 0),
    UNIQUE (cinema_id, name)
);

CREATE TABLE seat (
    id          UUID PRIMARY KEY,
    room_id     UUID        NOT NULL REFERENCES room (id),
    row_label   VARCHAR(2)  NOT NULL,
    number      INTEGER     NOT NULL CHECK (number > 0),
    grid_row    INTEGER     NOT NULL CHECK (grid_row > 0),
    grid_column INTEGER     NOT NULL CHECK (grid_column > 0),
    type        VARCHAR(20) NOT NULL CHECK (type IN ('STANDARD', 'WHEELCHAIR', 'COMPANION')),
    UNIQUE (room_id, row_label, number),
    UNIQUE (room_id, grid_row, grid_column)
);

CREATE TABLE showtime (
    id          UUID PRIMARY KEY,
    movie_id    UUID        NOT NULL REFERENCES movie (id),
    room_id     UUID        NOT NULL REFERENCES room (id),
    starts_at   TIMESTAMPTZ NOT NULL,
    ends_at     TIMESTAMPTZ NOT NULL,
    format      VARCHAR(10) NOT NULL CHECK (format IN ('TWO_D', 'THREE_D')),
    audio       VARCHAR(10) NOT NULL CHECK (audio IN ('DUBBED', 'SUBTITLED')),
    price_cents BIGINT      NOT NULL CHECK (price_cents > 0),
    CHECK (ends_at > starts_at)
);

CREATE INDEX showtime_movie_starts_at_idx ON showtime (movie_id, starts_at);
CREATE INDEX showtime_room_starts_at_idx ON showtime (room_id, starts_at);

-- reservation_id has no foreign key: reservations belong to another module (docs/05-architecture.md, rule 4).
CREATE TABLE showtime_seat (
    id             UUID PRIMARY KEY,
    showtime_id    UUID        NOT NULL REFERENCES showtime (id),
    seat_id        UUID        NOT NULL REFERENCES seat (id),
    status         VARCHAR(10) NOT NULL CHECK (status IN ('AVAILABLE', 'HELD', 'SOLD')),
    reservation_id UUID,
    version        BIGINT      NOT NULL DEFAULT 0,
    UNIQUE (showtime_id, seat_id),
    CHECK ((status = 'AVAILABLE') = (reservation_id IS NULL))
);

CREATE INDEX showtime_seat_reservation_idx ON showtime_seat (reservation_id);
