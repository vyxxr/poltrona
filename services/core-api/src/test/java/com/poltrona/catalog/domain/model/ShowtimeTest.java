package com.poltrona.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.shared.domain.Money;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShowtimeTest {

    private static final Instant NINE_PM = Instant.parse("2026-12-20T21:00:00Z");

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
}
