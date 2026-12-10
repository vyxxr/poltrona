package com.poltrona.reservation.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.reservation.application.port.in.CreateReservationCommand;
import com.poltrona.reservation.application.port.in.CreateReservationCommand.RequestedSeat;
import com.poltrona.reservation.domain.exception.ReservationNotFoundException;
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

class ConfirmReservationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Instant AFTER_DEADLINE = NOW.plusSeconds(11 * 60);

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final FakeCatalog catalog = new FakeCatalog(Money.ofCents(3600));
    private final ConfirmReservationService service = new ConfirmReservationService(reservations, catalog);

    private final UUID seatId = UUID.randomUUID();
    private final Reservation reservation = createReservation();

    @Test
    void confirmsAPendingReservation() {
        boolean confirmed = service.confirm(reservation.id());

        assertThat(confirmed).isTrue();
        assertThat(reservation.status()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void sellsTheSeatsOfTheConfirmedReservation() {
        service.confirm(reservation.id());

        assertThat(catalog.isSold(seatId)).isTrue();
    }

    @Test
    void confirmingTwiceDoesNothingTheSecondTime() {
        service.confirm(reservation.id());

        boolean confirmedAgain = service.confirm(reservation.id());

        assertThat(confirmedAgain).isTrue();
        assertThat(reservation.status()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void doesNotConfirmAnExpiredReservation() {
        reservation.expire(AFTER_DEADLINE);

        boolean confirmed = service.confirm(reservation.id());

        assertThat(confirmed).isFalse();
        assertThat(reservation.status()).isEqualTo(ReservationStatus.EXPIRED);
        assertThat(catalog.isSold(seatId)).isFalse();
    }

    @Test
    void doesNotConfirmACancelledReservation() {
        reservation.cancel(NOW);

        boolean confirmed = service.confirm(reservation.id());

        assertThat(confirmed).isFalse();
        assertThat(reservation.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(catalog.isSold(seatId)).isFalse();
    }

    @Test
    void rejectsAnUnknownReservation() {
        assertThatThrownBy(() -> service.confirm(UUID.randomUUID()))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    private Reservation createReservation() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        CreateReservationCommand command = new CreateReservationCommand(UUID.randomUUID(), UUID.randomUUID(),
                List.of(new RequestedSeat(seatId, TicketType.FULL)));
        return new CreateReservationService(reservations, catalog, catalog, clock).create(command);
    }
}
