package com.poltrona.reservation.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.PostgresTestConfiguration;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationItem;
import com.poltrona.reservation.domain.model.ReservationStatus;
import com.poltrona.reservation.domain.model.TicketType;
import com.poltrona.shared.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({PostgresTestConfiguration.class, JpaReservationRepository.class})
class JpaReservationRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Money FULL_PRICE = Money.ofCents(3600);

    @Autowired
    private JpaReservationRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private final UUID buyerId = UUID.randomUUID();
    private final UUID showtimeId = UUID.randomUUID();

    @Test
    void savesAndLoadsAReservationWithItsItems() {
        Reservation reservation = hold();

        saveAndClear(reservation);

        Reservation loaded = repository.findById(reservation.id()).orElseThrow();
        assertThat(loaded).usingRecursiveComparison().isEqualTo(reservation);
    }

    @Test
    void savesTheNewStatus() {
        Reservation reservation = hold();
        saveAndClear(reservation);

        reservation.cancel(NOW);
        saveAndClear(reservation);

        assertThat(repository.findById(reservation.id()).orElseThrow().status())
                .isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    void doesNotFindAnUnknownReservation() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    @Test
    void tellsWhenTheBuyerHasAPendingReservationForTheShowtime() {
        saveAndClear(hold());

        assertThat(repository.hasPending(buyerId, showtimeId)).isTrue();
        assertThat(repository.hasPending(UUID.randomUUID(), showtimeId)).isFalse();
        assertThat(repository.hasPending(buyerId, UUID.randomUUID())).isFalse();
    }

    @Test
    void aFinishedReservationIsNotPending() {
        Reservation reservation = hold();
        reservation.cancel(NOW);

        saveAndClear(reservation);

        assertThat(repository.hasPending(buyerId, showtimeId)).isFalse();
    }

    private Reservation hold() {
        return Reservation.hold(buyerId, showtimeId, List.of(
                ReservationItem.of(UUID.randomUUID(), TicketType.FULL, FULL_PRICE),
                ReservationItem.of(UUID.randomUUID(), TicketType.HALF, FULL_PRICE)), NOW);
    }

    private void saveAndClear(Reservation reservation) {
        repository.save(reservation);
        entityManager.flush();
        entityManager.clear();
    }
}
