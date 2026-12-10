package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.in.CancelReservationCommand;
import com.poltrona.reservation.application.port.in.CancelReservationUseCase;
import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.application.port.out.SeatReleasePort;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
import com.poltrona.reservation.domain.model.Reservation;
import java.time.Clock;
import java.util.UUID;

public class CancelReservationService implements CancelReservationUseCase {

    private final ReservationRepository reservations;
    private final SeatReleasePort seatReleases;
    private final Clock clock;

    public CancelReservationService(ReservationRepository reservations, SeatReleasePort seatReleases, Clock clock) {
        this.reservations = reservations;
        this.seatReleases = seatReleases;
        this.clock = clock;
    }

    @Override
    public void cancel(CancelReservationCommand command) {
        Reservation reservation = findOwnedBy(command.buyerId(), command.reservationId());
        reservation.cancel(clock.instant());
        seatReleases.release(reservation.showtimeId(), reservation.id());
        reservations.save(reservation);
    }

    // FR08: another buyer's reservation is reported as not found, so its existence is not revealed.
    private Reservation findOwnedBy(UUID buyerId, UUID reservationId) {
        return reservations.findById(reservationId)
                .filter(reservation -> reservation.buyerId().equals(buyerId))
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
    }
}
