package com.poltrona.reservation.application.port.in;

import com.poltrona.reservation.domain.model.Reservation;

public interface CreateReservationUseCase {

    Reservation create(CreateReservationCommand command);
}
