package com.poltrona.reservation.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.reservation.domain.exception.InvalidReservationException;
import com.poltrona.reservation.domain.exception.ReservationStatusException;
import com.poltrona.shared.domain.Money;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ReservationTest {

    private static final Instant NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final Instant BEFORE_DEADLINE = NOW.plusSeconds(9 * 60);
    private static final Instant DEADLINE = NOW.plusSeconds(10 * 60);
    private static final Money FULL_PRICE = Money.ofCents(3600);

    @Test
    void holdsTheSeatsForTenMinutes() {
        Reservation reservation = hold(items(2));

        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
        assertThat(reservation.createdAt()).isEqualTo(NOW);
        assertThat(reservation.expiresAt()).isEqualTo(DEADLINE);
    }

    @Test
    void totalIsTheSumOfTheItemPrices() {
        Reservation reservation = hold(List.of(
                ReservationItem.of(UUID.randomUUID(), TicketType.FULL, FULL_PRICE),
                ReservationItem.of(UUID.randomUUID(), TicketType.HALF, FULL_PRICE)));

        assertThat(reservation.totalAmount()).isEqualTo(Money.ofCents(5400));
    }

    @Test
    void requiresAtLeastOneSeat() {
        assertThatThrownBy(() -> hold(List.of())).isInstanceOf(InvalidReservationException.class);
    }

    @Test
    void allowsUpToEightSeats() {
        assertThat(hold(items(8)).items()).hasSize(8);
        assertThatThrownBy(() -> hold(items(9))).isInstanceOf(InvalidReservationException.class);
    }

    @Test
    void rejectsTheSameSeatTwice() {
        UUID seat = UUID.randomUUID();

        assertThatThrownBy(() -> hold(List.of(
                ReservationItem.of(seat, TicketType.FULL, FULL_PRICE),
                ReservationItem.of(seat, TicketType.HALF, FULL_PRICE))))
                .isInstanceOf(InvalidReservationException.class);
    }

    @Test
    void isActiveOnlyBeforeTheDeadline() {
        Reservation reservation = hold(items(1));

        assertThat(reservation.isActiveAt(BEFORE_DEADLINE)).isTrue();
        assertThat(reservation.isActiveAt(DEADLINE)).isFalse();
        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void isOverdueOnlyWhenStillPendingAtTheDeadline() {
        Reservation pending = hold(items(1));
        Reservation cancelled = hold(items(1));
        cancelled.cancel(BEFORE_DEADLINE);

        assertThat(pending.isOverdueAt(BEFORE_DEADLINE)).isFalse();
        assertThat(pending.isOverdueAt(DEADLINE)).isTrue();
        assertThat(cancelled.isOverdueAt(DEADLINE)).isFalse();
    }

    @Test
    void buyerCanCancelBeforeTheDeadline() {
        Reservation reservation = hold(items(1));

        reservation.cancel(BEFORE_DEADLINE);

        assertThat(reservation.status()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.isActiveAt(BEFORE_DEADLINE)).isFalse();
    }

    @Test
    void buyerCannotCancelAfterTheDeadline() {
        Reservation reservation = hold(items(1));

        assertThatThrownBy(() -> reservation.cancel(DEADLINE))
                .isInstanceOf(ReservationStatusException.class);
    }

    @Test
    void activeReservationCanBePaidForItsTotal() {
        Reservation reservation = hold(items(2));

        assertThat(reservation.amountToPayAt(BEFORE_DEADLINE)).isEqualTo(Money.ofCents(7200));
    }

    @Test
    void overdueReservationCannotBePaidEvenBeforeItIsExpired() {
        Reservation reservation = hold(items(1));

        assertThatThrownBy(() -> reservation.amountToPayAt(DEADLINE))
                .isInstanceOf(ReservationStatusException.class);
        assertThat(reservation.status()).isEqualTo(ReservationStatus.PENDING);
    }

    @Test
    void cancelledReservationCannotBePaid() {
        Reservation reservation = hold(items(1));
        reservation.cancel(BEFORE_DEADLINE);

        assertThatThrownBy(() -> reservation.amountToPayAt(BEFORE_DEADLINE))
                .isInstanceOf(ReservationStatusException.class);
    }

    @Test
    void confirmsAPendingReservationEvenAfterTheDeadline() {
        Reservation reservation = hold(items(1));

        reservation.confirm();

        assertThat(reservation.status()).isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void expiresAtTheDeadline() {
        Reservation reservation = hold(items(1));

        reservation.expire(DEADLINE);

        assertThat(reservation.status()).isEqualTo(ReservationStatus.EXPIRED);
    }

    @Test
    void cannotExpireBeforeTheDeadline() {
        Reservation reservation = hold(items(1));

        assertThatThrownBy(() -> reservation.expire(BEFORE_DEADLINE))
                .isInstanceOf(ReservationStatusException.class);
    }

    @Test
    void confirmedReservationNeverChanges() {
        Reservation reservation = hold(items(1));
        reservation.confirm();

        assertThatThrownBy(() -> reservation.cancel(BEFORE_DEADLINE)).isInstanceOf(ReservationStatusException.class);
        assertThatThrownBy(() -> reservation.expire(DEADLINE)).isInstanceOf(ReservationStatusException.class);
        assertThatThrownBy(reservation::confirm).isInstanceOf(ReservationStatusException.class);
    }

    @Test
    void expiredReservationCannotBeConfirmed() {
        Reservation reservation = hold(items(1));
        reservation.expire(DEADLINE);

        assertThatThrownBy(reservation::confirm).isInstanceOf(ReservationStatusException.class);
    }

    private Reservation hold(List<ReservationItem> items) {
        return Reservation.hold(UUID.randomUUID(), UUID.randomUUID(), items, NOW);
    }

    private List<ReservationItem> items(int count) {
        return IntStream.range(0, count)
                .mapToObj(i -> ReservationItem.of(UUID.randomUUID(), TicketType.FULL, FULL_PRICE))
                .toList();
    }
}
