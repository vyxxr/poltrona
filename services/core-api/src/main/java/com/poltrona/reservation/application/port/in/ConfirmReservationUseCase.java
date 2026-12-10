package com.poltrona.reservation.application.port.in;

import java.util.UUID;

public interface ConfirmReservationUseCase {

    void confirm(UUID reservationId);
}
