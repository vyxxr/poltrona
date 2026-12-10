package com.poltrona.reservation.application.port.in;

import java.util.UUID;

public interface ExpireReservationUseCase {

    void expire(UUID reservationId);
}
