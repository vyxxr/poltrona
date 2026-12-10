package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.in.ExpireReservationUseCase;
import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.application.port.out.SeatReleasePort;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
import com.poltrona.reservation.domain.model.Reservation;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

public class ExpireReservationService implements ExpireReservationUseCase {

    private final ReservationRepository reservations;
    private final SeatReleasePort seatReleases;
    private final Clock clock;

    public ExpireReservationService(ReservationRepository reservations, SeatReleasePort seatReleases, Clock clock) {
        this.reservations = reservations;
        this.seatReleases = seatReleases;
        this.clock = clock;
    }

    /**
     * FR07. Does nothing if the reservation is no longer pending (repeated message, already cancelled or confirmed)
     * or not yet overdue (early message): the sweep job expires it later.
     */
    @Override
    public void expire(UUID reservationId) {
        Reservation reservation = reservations.findById(reservationId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));
        Instant now = clock.instant();
        if (!reservation.isOverdueAt(now)) {
            return;
        }
        // Phase 4.5: ask the payment gateway first and capture an authorized payment instead (BR10).
        reservation.expire(now);
        seatReleases.release(reservation.showtimeId(), reservation.id());
        reservations.save(reservation);
    }
}
