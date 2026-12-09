package com.poltrona.reservation.application.port.out;

import java.util.List;
import java.util.UUID;

/** Holds the showtime seats in the catalog module, which owns their status. */
public interface SeatHoldPort {

    void hold(UUID showtimeId, List<UUID> showtimeSeatIds, UUID reservationId);
}
