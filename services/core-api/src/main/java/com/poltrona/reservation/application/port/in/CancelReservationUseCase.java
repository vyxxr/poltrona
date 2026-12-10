package com.poltrona.reservation.application.port.in;

public interface CancelReservationUseCase {

    void cancel(CancelReservationCommand command);
}
