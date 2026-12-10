package com.poltrona.reservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.reservation.application.port.in.CancelReservationCommand;
import com.poltrona.reservation.application.port.in.CreateReservationCommand;
import com.poltrona.reservation.application.port.in.CreateReservationCommand.RequestedSeat;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
import com.poltrona.reservation.domain.exception.ReservationStatusException;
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

class CancelReservationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Instant AFTER_DEADLINE = NOW.plusSeconds(11 * 60);

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final FakeCatalog catalog = new FakeCatalog(Money.ofCents(3600));

    private final UUID buyerId = UUID.randomUUID();
    private final UUID seatId = UUID.randomUUID();
    private final Reservation reservation = createReservation();

    @Test
    void cancelsThePendingReservationOfTheBuyer() {
        cancelAt(NOW, buyerId, reservation.id());

        assertThat(reservation.status()).isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    void releasesTheSeatsImmediately() {
        cancelAt(NOW, buyerId, reservation.id());

        assertThat(catalog.holderOf(seatId)).isEmpty();
    }

    @Test
    void reportsAnotherBuyersReservationAsNotFound() {
        UUID anotherBuyer = UUID.randomUUID();

        assertThatThrownBy(() -> cancelAt(NOW, anotherBuyer, reservation.id()))
                .isInstanceOf(ReservationNotFoundException.class);
        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
        assertThat(catalog.holderOf(seatId)).contains(reservation.id());
    }

    @Test
    void rejectsAnUnknownReservation() {
        assertThatThrownBy(() -> cancelAt(NOW, buyerId, UUID.randomUUID()))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    @Test
    void cannotCancelAnOverdueReservation() {
        assertThatThrownBy(() -> cancelAt(AFTER_DEADLINE, buyerId, reservation.id()))
                .isInstanceOf(ReservationStatusException.class);
        assertThat(catalog.holderOf(seatId)).contains(reservation.id());
    }

    private void cancelAt(Instant now, UUID buyerId, UUID reservationId) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        new CancelReservationService(reservations, catalog, clock)
                .cancel(new CancelReservationCommand(buyerId, reservationId));
    }

    private Reservation createReservation() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        CreateReservationCommand command = new CreateReservationCommand(buyerId, UUID.randomUUID(),
                List.of(new RequestedSeat(seatId, TicketType.FULL)));
        return new CreateReservationService(reservations, catalog, catalog, clock).create(command);
    }
}
