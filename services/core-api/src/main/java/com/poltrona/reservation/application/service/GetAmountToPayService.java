package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.in.GetAmountToPayUseCase;
import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
import com.poltrona.shared.domain.Money;
import java.time.Clock;
import java.util.UUID;

public class GetAmountToPayService implements GetAmountToPayUseCase {

    private final ReservationRepository reservations;
    private final Clock clock;

    public GetAmountToPayService(ReservationRepository reservations, Clock clock) {
        this.reservations = reservations;
        this.clock = clock;
    }

    // FR08: another buyer's reservation is reported as not found, so its existence is not revealed.
    @Override
    public Money amountToPay(UUID buyerId, UUID reservationId) {
        return reservations.findById(reservationId)
                .filter(reservation -> reservation.buyerId().equals(buyerId))
                .orElseThrow(() -> new ReservationNotFoundException(reservationId))
                .amountToPayAt(clock.instant());
    }
}
