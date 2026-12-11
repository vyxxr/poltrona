package com.poltrona.catalog.domain.model;

import com.poltrona.catalog.domain.exception.SeatUnavailableException;
import java.util.Optional;
import java.util.UUID;

public class ShowtimeSeat {

    private final UUID id;
    private final UUID seatId;
    private ShowtimeSeatStatus status;
    private UUID reservationId;

    private ShowtimeSeat(UUID id, UUID seatId, ShowtimeSeatStatus status, UUID reservationId) {
        this.id = id;
        this.seatId = seatId;
        this.status = status;
        this.reservationId = reservationId;
    }

    public static ShowtimeSeat available(UUID seatId) {
        return new ShowtimeSeat(UUID.randomUUID(), seatId, ShowtimeSeatStatus.AVAILABLE, null);
    }

    /** Rebuilds a seat as it was saved; {@code reservationId} is null when the seat is available. */
    public static ShowtimeSeat restore(UUID id, UUID seatId, ShowtimeSeatStatus status, UUID reservationId) {
        return new ShowtimeSeat(id, seatId, status, reservationId);
    }

    /** BR01: only an available seat can be held. */
    public void hold(UUID reservationId) {
        if (status != ShowtimeSeatStatus.AVAILABLE) {
            throw new SeatUnavailableException(id);
        }
        this.status = ShowtimeSeatStatus.HELD;
        this.reservationId = reservationId;
    }

    public void release(UUID reservationId) {
        requireHeldBy(reservationId);
        this.status = ShowtimeSeatStatus.AVAILABLE;
        this.reservationId = null;
    }

    public void sell(UUID reservationId) {
        requireHeldBy(reservationId);
        this.status = ShowtimeSeatStatus.SOLD;
    }

    public boolean isHeldBy(UUID reservationId) {
        return status == ShowtimeSeatStatus.HELD && reservationId.equals(this.reservationId);
    }

    // Guards against a late or duplicate message from an old reservation touching a seat it no longer holds.
    private void requireHeldBy(UUID reservationId) {
        if (!isHeldBy(reservationId)) {
            throw new IllegalStateException("Seat " + id + " is not held by reservation " + reservationId);
        }
    }

    public UUID id() {
        return id;
    }

    public UUID seatId() {
        return seatId;
    }

    public ShowtimeSeatStatus status() {
        return status;
    }

    public Optional<UUID> reservationId() {
        return Optional.ofNullable(reservationId);
    }
}
