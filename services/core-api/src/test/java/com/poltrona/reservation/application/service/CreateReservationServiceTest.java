package com.poltrona.reservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.reservation.application.port.in.CreateReservationCommand;
import com.poltrona.reservation.application.port.in.CreateReservationCommand.RequestedSeat;
import com.poltrona.reservation.domain.exception.PendingReservationExistsException;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationStatus;
import com.poltrona.reservation.domain.model.TicketType;
import com.poltrona.shared.domain.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CreateReservationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Instant AFTER_DEADLINE = NOW.plusSeconds(11 * 60);
    private static final Money FULL_PRICE = Money.ofCents(3600);

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final FakeCatalog catalog = new FakeCatalog(FULL_PRICE);

    private final UUID buyerId = UUID.randomUUID();
    private final UUID showtimeId = UUID.randomUUID();

    @Test
    void createsAPendingReservationPricedByTheCatalocreatesAPendingReservationPricedByTheCatag() {
        Reservation reservation = createAt(NOW, command(showtimeId,
                new RequestedSeat(UUID.randomUUID(), TicketType.FULL),
                new RequestedSeat(UUID.randomUUID(), TicketType.HALF)));

        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
        assertThat(reservation.totalAmount()).isEqualTo(Money.ofCents(5400));
        assertThat(reservations.findById(reservation.id())).contains(reservation);
    }

    @Test
    void holdsTheRequestedSeatsForTheNewReservation() {
        UUID seatId = UUID.randomUUID();

        Reservation reservation = createAt(NOW, command(showtimeId, new RequestedSeat(seatId, TicketType.FULL)));

        assertThat(catalog.holderOf(seatId)).contains(reservation.id());
    }

    @Test
    void rejectsASecondPendingReservationForTheSameShowtime() {
        createAt(NOW, command(showtimeId, aSeat()));
        UUID secondSeat = UUID.randomUUID();

        assertThatThrownBy(() -> createAt(NOW, command(showtimeId, new RequestedSeat(secondSeat, TicketType.FULL))))
                .isInstanceOf(PendingReservationExistsException.class);
        assertThat(catalog.holderOf(secondSeat)).isEmpty();
    }

    @Test
    void anOverdueReservationStillCountsUntilItIsExpired() {
        createAt(NOW, command(showtimeId, aSeat()));

        assertThatThrownBy(() -> createAt(AFTER_DEADLINE, command(showtimeId, aSeat())))
                .isInstanceOf(PendingReservationExistsException.class);
    }

    @Test
    void allowsANewReservationAfterThePreviousOneIsCancelled() {
        Reservation first = createAt(NOW, command(showtimeId, aSeat()));
        first.cancel(NOW);

        Reservation second = createAt(NOW, command(showtimeId, aSeat()));

        assertThat(second.status()).isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void allowsPendingReservationsInDifferentShowtimes() {
        createAt(NOW, command(showtimeId, aSeat()));

        Reservation other = createAt(NOW, command(UUID.randomUUID(), aSeat()));

        assertThat(other.status()).isEqualTo(ReservationStatus.PENDING);
    }

    private Reservation createAt(Instant now, CreateReservationCommand command) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        return new CreateReservationService(reservations, catalog, catalog, clock).create(command);
    }

    private CreateReservationCommand command(UUID showtimeId, RequestedSeat... seats) {
        return new CreateReservationCommand(buyerId, showtimeId, List.of(seats));
    }

    private static RequestedSeat aSeat() {
        return new RequestedSeat(UUID.randomUUID(), TicketType.FULL);
    }
}
