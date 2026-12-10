package com.poltrona.reservation.application.port.out;

import java.util.UUID;

/** Makes a reservation's seats available again in the catalog module, which owns their status. */
public interface SeatReleasePort {

    void release(UUID showtimeId, UUID reservationId);
}
