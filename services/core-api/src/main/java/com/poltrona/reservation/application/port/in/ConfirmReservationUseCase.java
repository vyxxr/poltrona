package com.poltrona.reservation.application.port.in;

import java.util.UUID;

public interface ConfirmReservationUseCase {

    /** Returns false if the reservation was already expired or cancelled, so the payment must be cancelled. */
    boolean confirm(UUID reservationId);
}
