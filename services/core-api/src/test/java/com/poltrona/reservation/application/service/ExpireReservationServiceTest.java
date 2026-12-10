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

class ExpireReservationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Instant BEFORE_DEADLINE = NOW.plusSeconds(9 * 60);
    private static final Instant AFTER_DEADLINE = NOW.plusSeconds(11 * 60);

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final FakeCatalog catalog = new FakeCatalog(Money.ofCents(3600));

    private final UUID seatId = UUID.randomUUID();
    private final Reservation reservation = createReservation();

    @Test
    void expiresAnOverdueReservation() {
        expireAt(AFTER_DEADLINE, reservation.id());

        assertThat(reservation.status()).isEqualTo(ReservationStatus.EXPIRED);
    }

    @Test
    void releasesTheSeatsOfTheExpiredReservation() {
        expireAt(AFTER_DEADLINE, reservation.id());

        assertThat(catalog.holderOf(seatId)).isEmpty();
    }

    @Test
    void ignoresAReservationStillWithinTheDeadline() {
        expireAt(BEFORE_DEADLINE, reservation.id());

        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
        assertThat(catalog.holderOf(seatId)).contains(reservation.id());
    }

    @Test
    void ignoresAReservationThatIsNoLongerPending() {
        reservation.cancel(BEFORE_DEADLINE);

        expireAt(AFTER_DEADLINE, reservation.id());

        assertThat(reservation.status()).isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    void expiringTwiceDoesNothingTheSecondTime() {
        expireAt(AFTER_DEADLINE, reservation.id());

        expireAt(AFTER_DEADLINE, reservation.id());

        assertThat(reservation.status()).isEqualTo(ReservationStatus.EXPIRED);
    }

    @Test
    void rejectsAnUnknownReservation() {
        assertThatThrownBy(() -> expireAt(AFTER_DEADLINE, UUID.randomUUID()))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    private void expireAt(Instant now, UUID reservationId) {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        new ExpireReservationService(reservations, catalog, clock).expire(reservationId);
    }

    private Reservation createReservation() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        CreateReservationCommand command = new CreateReservationCommand(UUID.randomUUID(), UUID.randomUUID(),
                List.of(new RequestedSeat(seatId, TicketType.FULL)));
        return new CreateReservationService(reservations, catalog, catalog, clock).create(command);
    }
}
