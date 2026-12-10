package com.poltrona.payment.application.port.out;

import java.util.UUID;

public interface ReservationConfirmationPort {

    /** BR11: returns false if the reservation was already expired or cancelled, so the payment must be cancelled. */
    boolean confirm(UUID reservationId);
}
