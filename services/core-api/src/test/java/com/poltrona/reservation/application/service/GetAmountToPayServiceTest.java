package com.poltrona.reservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.reservation.application.port.in.CreateReservationCommand;
import com.poltrona.reservation.application.port.in.CreateReservationCommand.RequestedSeat;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
import com.poltrona.reservation.domain.exception.ReservationStatusException;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.TicketType;
import com.poltrona.shared.domain.Money;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetAmountToPayServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Instant AFTER_DEADLINE = NOW.plusSeconds(11 * 60);

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final FakeCatalog catalog = new FakeCatalog(Money.ofCents(3600));

    private final UUID buyerId = UUID.randomUUID();
    private final Reservation reservation = createReservation();

    @Test
    void returnsTheTotalOfTheBuyersActiveReservation() {
        assertThat(amountToPayAt(NOW, buyerId, reservation.id())).isEqualTo(Money.ofCents(5400));
    }

    @Test
    void reportsAnotherBuyersReservationAsNotFound() {
        UUID anotherBuyer = UUID.randomUUID();

        assertThatThrownBy(() -> amountToPayAt(NOW, anotherBuyer, reservation.id()))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    @Test
    void rejectsAnUnknownReservation() {
        assertThatThrownBy(() -> amountToPayAt(NOW, buyerId, UUID.randomUUID()))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    @Test
    void rejectsAnOverdueReservation() {
        assertThatThrownBy(() -> amountToPayAt(AFTER_DEADLINE, buyerId, reservation.id()))
                .isInstanceOf(ReservationStatusException.class);
    }

    private Money amountToPayAt(Instant now, UUID buyerId, UUID reservationId) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        return new GetAmountToPayService(reservations, clock).amountToPay(buyerId, reservationId);
    }

    private Reservation createReservation() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        CreateReservationCommand command = new CreateReservationCommand(buyerId, UUID.randomUUID(), List.of(
                new RequestedSeat(UUID.randomUUID(), TicketType.FULL),
                new RequestedSeat(UUID.randomUUID(), TicketType.HALF)));
        return new CreateReservationService(reservations, catalog, catalog, clock).create(command);
    }
}
