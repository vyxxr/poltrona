-- reservation_id has no foreign key: reservations belong to another module (docs/05-architecture.md, rule 4).
-- It is unique because the reservation id is the idempotency key at the gateway: one payment per reservation,
-- even if two "start payment" requests race.
CREATE TABLE payment (
    id                 UUID PRIMARY KEY,
    reservation_id     UUID         NOT NULL UNIQUE,
    provider           VARCHAR(20)  NOT NULL,
    external_reference VARCHAR(255) NOT NULL UNIQUE,
    amount_cents       BIGINT       NOT NULL CHECK (amount_cents > 0),
    status             VARCHAR(10)  NOT NULL
        CHECK (status IN ('CREATED', 'DECLINED', 'AUTHORIZED', 'CAPTURED', 'CANCELLED'))
);
