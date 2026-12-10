package com.poltrona.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.catalog.domain.exception.SalesClosedException;
import com.poltrona.catalog.domain.exception.SeatNotInShowtimeException;
import com.poltrona.catalog.domain.exception.SeatUnavailableException;
import com.poltrona.shared.domain.Money;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShowtimeTest {

    private static final Instant NINE_PM = Instant.parse("2026-12-20T21:00:00Z");
    private static final Instant ONE_HOUR_BEFORE = NINE_PM.minusSeconds(60 * 60);

    private final Room room = new RoomLayoutParser().parse("Sala 1", """
            A  SS_S
            B  WC_S
            """);

    @Test
    void createsAnAvailableSeatForEverySeatInTheRoom() {
        Showtime showtime = schedule(Money.ofCents(3600));

        assertThat(showtime.seats())
                .extracting(ShowtimeSeat::seatId)
                .containsExactlyElementsOf(room.seats().stream().map(Seat::id).toList());
        assertThat(showtime.seats())
                .extracting(ShowtimeSeat::status)
                .containsOnly(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void endsAfterTheMovieRuntimePlusTwentyMinutes() {
        Showtime showtime = schedule(Money.ofCents(3600));

        assertThat(showtime.endsAt()).isEqualTo(Instant.parse("2026-12-20T23:20:00Z"));
    }

    @Test
    void halfPriceIsHalfOfTheFullPrice() {
        Showtime showtime = schedule(Money.ofCents(3601));

        assertThat(showtime.halfPrice()).isEqualTo(Money.ofCents(1800));
    }

    @Test
    void isOpenForSalesOnlyBeforeItStarts() {
        Showtime showtime = schedule(Money.ofCents(3600));

        assertThat(showtime.isOpenForSalesAt(NINE_PM.minusSeconds(1))).isTrue();
        assertThat(showtime.isOpenForSalesAt(NINE_PM)).isFalse();
    }

    @Test
    void holdsTheRequestedSeatsForTheReservation() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat first = showtime.seats().get(0);
        ShowtimeSeat second = showtime.seats().get(1);
        UUID reservationId = UUID.randomUUID();

        showtime.hold(List.of(first.id(), second.id()), reservationId, ONE_HOUR_BEFORE);

        assertThat(first.reservationId()).contains(reservationId);
        assertThat(second.reservationId()).contains(reservationId);
        assertThat(showtime.seats().get(2).status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void cannotHoldSeatsAfterSalesClose() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat seat = showtime.seats().get(0);

        assertThatThrownBy(() -> showtime.hold(List.of(seat.id()), UUID.randomUUID(), NINE_PM))
                .isInstanceOf(SalesClosedException.class);
        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void holdsNoSeatIfOneIsFromAnotherShowtime() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat ownSeat = showtime.seats().get(0);
        ShowtimeSeat otherShowtimeSeat = schedule(Money.ofCents(3600)).seats().get(0);

        assertThatThrownBy(() -> showtime.hold(
                List.of(ownSeat.id(), otherShowtimeSeat.id()), UUID.randomUUID(), ONE_HOUR_BEFORE))
                .isInstanceOf(SeatNotInShowtimeException.class);
        assertThat(ownSeat.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void holdsNoSeatIfOneIsUnavailable() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat free = showtime.seats().get(0);
        ShowtimeSeat taken = showtime.seats().get(1);
        showtime.hold(List.of(taken.id()), UUID.randomUUID(), ONE_HOUR_BEFORE);

        assertThatThrownBy(() -> showtime.hold(List.of(free.id(), taken.id()), UUID.randomUUID(), ONE_HOUR_BEFORE))
                .isInstanceOf(SeatUnavailableException.class);
        assertThat(free.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void wheelchairAndCompanionSeatsCanBeHeldByAnyBuyer() {
        Showtime showtime = schedule(Money.ofCents(3600));
        List<ShowtimeSeat> prioritySeats = seatsOfType(showtime, SeatType.WHEELCHAIR, SeatType.COMPANION);

        showtime.hold(prioritySeats.stream().map(ShowtimeSeat::id).toList(), UUID.randomUUID(), ONE_HOUR_BEFORE);

        assertThat(prioritySeats).hasSize(2)
                .extracting(ShowtimeSeat::status)
                .containsOnly(ShowtimeSeatStatus.HELD);
    }

    @Test
    void releasesOnlyTheSeatsHeldByTheReservation() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat mine = showtime.seats().get(0);
        ShowtimeSeat someoneElses = showtime.seats().get(1);
        UUID reservationId = UUID.randomUUID();
        UUID otherReservationId = UUID.randomUUID();
        showtime.hold(List.of(mine.id()), reservationId, ONE_HOUR_BEFORE);
        showtime.hold(List.of(someoneElses.id()), otherReservationId, ONE_HOUR_BEFORE);

        showtime.releaseSeatsOf(reservationId);

        assertThat(mine.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
        assertThat(mine.reservationId()).isEmpty();
        assertThat(someoneElses.reservationId()).contains(otherReservationId);
    }

    @Test
    void releasingTwiceDoesNothingTheSecondTime() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat seat = showtime.seats().get(0);
        UUID reservationId = UUID.randomUUID();
        showtime.hold(List.of(seat.id()), reservationId, ONE_HOUR_BEFORE);
        showtime.releaseSeatsOf(reservationId);

        showtime.releaseSeatsOf(reservationId);

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void sellsOnlyTheSeatsHeldByTheReservation() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat mine = showtime.seats().get(0);
        ShowtimeSeat someoneElses = showtime.seats().get(1);
        UUID reservationId = UUID.randomUUID();
        showtime.hold(List.of(mine.id()), reservationId, ONE_HOUR_BEFORE);
        showtime.hold(List.of(someoneElses.id()), UUID.randomUUID(), ONE_HOUR_BEFORE);

        showtime.sellSeatsOf(reservationId);

        assertThat(mine.status()).isEqualTo(ShowtimeSeatStatus.SOLD);
        assertThat(someoneElses.status()).isEqualTo(ShowtimeSeatStatus.HELD);
    }

    @Test
    void sellingTwiceDoesNothingTheSecondTime() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat seat = showtime.seats().get(0);
        UUID reservationId = UUID.randomUUID();
        showtime.hold(List.of(seat.id()), reservationId, ONE_HOUR_BEFORE);
        showtime.sellSeatsOf(reservationId);

        showtime.sellSeatsOf(reservationId);

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.SOLD);
    }

    @Test
    void releasingDoesNotFreeSoldSeats() {
        Showtime showtime = schedule(Money.ofCents(3600));
        ShowtimeSeat seat = showtime.seats().get(0);
        UUID reservationId = UUID.randomUUID();
        showtime.hold(List.of(seat.id()), reservationId, ONE_HOUR_BEFORE);
        showtime.sellSeatsOf(reservationId);

        showtime.releaseSeatsOf(reservationId);

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.SOLD);
    }

    @Test
    void overlapsAShowtimeInTheSameRoomThatStartsBeforeItEnds() {
        Showtime ninePm = scheduleAt(room, NINE_PM);
        Showtime elevenPm = scheduleAt(room, Instant.parse("2026-12-20T23:00:00Z"));

        assertThat(ninePm.overlaps(elevenPm)).isTrue();
        assertThat(elevenPm.overlaps(ninePm)).isTrue();
    }

    @Test
    void doesNotOverlapAShowtimeThatStartsWhenItEnds() {
        Showtime ninePm = scheduleAt(room, NINE_PM);
        Showtime next = scheduleAt(room, ninePm.endsAt());

        assertThat(ninePm.overlaps(next)).isFalse();
    }

    @Test
    void showtimesInDifferentRoomsNeverOverlap() {
        Room otherRoom = new RoomLayoutParser().parse("Sala 2", """
                A  SS
                """);

        assertThat(scheduleAt(room, NINE_PM).overlaps(scheduleAt(otherRoom, NINE_PM))).isFalse();
    }

    @Test
    void rejectsAFreeShowtime() {
        assertThatThrownBy(() -> schedule(Money.ofCents(0)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private Showtime schedule(Money price) {
        return Showtime.schedule(UUID.randomUUID(), Duration.ofMinutes(120), room, NINE_PM,
                ShowtimeFormat.TWO_D, AudioType.SUBTITLED, price);
    }

    private Showtime scheduleAt(Room room, Instant startsAt) {
        return Showtime.schedule(UUID.randomUUID(), Duration.ofMinutes(120), room, startsAt,
                ShowtimeFormat.TWO_D, AudioType.SUBTITLED, Money.ofCents(3600));
    }

    private List<ShowtimeSeat> seatsOfType(Showtime showtime, SeatType... types) {
        List<UUID> seatIds = room.seats().stream()
                .filter(seat -> List.of(types).contains(seat.type()))
                .map(Seat::id)
                .toList();
        return showtime.seats().stream()
                .filter(seat -> seatIds.contains(seat.seatId()))
                .toList();
    }
}
