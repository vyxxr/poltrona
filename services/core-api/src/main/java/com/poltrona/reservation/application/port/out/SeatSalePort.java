package com.poltrona.reservation.application.port.out;

import java.util.UUID;

/** Marks a confirmed reservation's seats as sold in the catalog module, which owns their status. */
public interface SeatSalePort {

    void sell(UUID showtimeId, UUID reservationId);
}
