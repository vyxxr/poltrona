package com.poltrona.reservation.domain.exception;

import java.util.UUID;

public class PendingReservationExistsException extends RuntimeException {

    public PendingReservationExistsException(UUID buyerId, UUID showtimeId) {
        super("Buyer " + buyerId + " already has a pending reservation for showtime " + showtimeId);
    }
}
