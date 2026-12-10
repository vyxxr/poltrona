package com.poltrona.payment.adapter.out.reservation;

import com.poltrona.payment.application.port.out.ReservationConfirmationPort;
import com.poltrona.reservation.application.port.in.ConfirmReservationUseCase;
import java.util.UUID;

public class ReservationConfirmationAdapter implements ReservationConfirmationPort {

    private final ConfirmReservationUseCase confirmReservation;

    public ReservationConfirmationAdapter(ConfirmReservationUseCase confirmReservation) {
        this.confirmReservation = confirmReservation;
    }

    @Override
    public boolean confirm(UUID reservationId) {
        return confirmReservation.confirm(reservationId);
    }
}
