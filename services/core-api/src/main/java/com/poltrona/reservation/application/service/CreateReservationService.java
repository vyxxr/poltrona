package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.in.CreateReservationCommand;
import com.poltrona.reservation.application.port.in.CreateReservationUseCase;
import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.application.port.out.SeatHoldPort;
import com.poltrona.reservation.application.port.out.ShowtimePricePort;
import com.poltrona.reservation.domain.exception.PendingReservationExistsException;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationItem;
import com.poltrona.shared.domain.Money;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class CreateReservationService implements CreateReservationUseCase {

    private final ReservationRepository reservations;
    private final ShowtimePricePort showtimePrices;
    private final SeatHoldPort seatHolds;
    private final Clock clock;

    public CreateReservationService(ReservationRepository reservations, ShowtimePricePort showtimePrices,
                                    SeatHoldPort seatHolds, Clock clock) {
        this.reservations = reservations;
        this.showtimePrices = showtimePrices;
        this.seatHolds = seatHolds;
        this.clock = clock;
    }

    @Override
    public Reservation create(CreateReservationCommand command) {
        requireNoPendingReservation(command.buyerId(), command.showtimeId());
        Reservation reservation = Reservation.hold(command.buyerId(), command.showtimeId(),
                priceItems(command), clock.instant());
        seatHolds.hold(command.showtimeId(), seatIdsOf(reservation), reservation.id());
        reservations.save(reservation);
        return reservation;
    }

    // BR03. An overdue reservation still counts until it is expired: it may yet be confirmed (BR10, BR11).
    private void requireNoPendingReservation(UUID buyerId, UUID showtimeId) {
        if (reservations.hasPending(buyerId, showtimeId)) {
            throw new PendingReservationExistsException(buyerId, showtimeId);
        }
    }

    /** BR12, BR14: prices come from the showtime, never from the request. */
    private List<ReservationItem> priceItems(CreateReservationCommand command) {
        Money fullPrice = showtimePrices.fullPriceOf(command.showtimeId());
        return command.seats().stream()
                .map(seat -> ReservationItem.of(seat.showtimeSeatId(), seat.ticketType(), fullPrice))
                .toList();
    }

    private static List<UUID> seatIdsOf(Reservation reservation) {
        return reservation.items().stream().map(ReservationItem::showtimeSeatId).toList();
    }
}
