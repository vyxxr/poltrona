package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.in.ConfirmReservationUseCase;
import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.application.port.out.SeatSalePort;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationStatus;
import java.util.UUID;

public class ConfirmReservationService implements ConfirmReservationUseCase {

    private final ReservationRepository reservations;
    private final SeatSalePort seatSales;

    public ConfirmReservationService(ReservationRepository reservations, SeatSalePort seatSales) {
        this.reservations = reservations;
        this.seatSales = seatSales;
    }

    /**
     * BR11. A repeated confirmation does nothing. An expired or cancelled reservation is rejected,
     * so the caller knows to cancel the payment authorization instead.
     */
    @Override
    public void confirm(UUID reservationId) {
        Reservation reservation = reservations.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        if (reservation.status() == ReservationStatus.CONFIRMED) {
            return;
        }
        reservation.confirm();
        seatSales.sell(reservation.showtimeId(), reservation.id());
        reservations.save(reservation);
    }
}
