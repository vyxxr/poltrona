package com.poltrona.catalog.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.catalog.application.port.in.HoldShowtimeSeatsCommand;
import com.poltrona.catalog.domain.exception.SalesClosedException;
import com.poltrona.catalog.domain.exception.SeatUnavailableException;
import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.catalog.domain.model.AudioType;
import com.poltrona.catalog.domain.model.Room;
import com.poltrona.catalog.domain.model.RoomLayoutParser;
import com.poltrona.catalog.domain.model.Showtime;
import com.poltrona.catalog.domain.model.ShowtimeFormat;
import com.poltrona.catalog.domain.model.ShowtimeSeat;
import com.poltrona.catalog.domain.model.ShowtimeSeatStatus;
import com.poltrona.shared.domain.Money;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HoldShowtimeSeatsServiceTest {

    private static final Instant NINE_PM = Instant.parse("2026-12-20T21:00:00Z");
    private static final Instant ONE_HOUR_BEFORE = NINE_PM.minusSeconds(60 * 60);

    private final InMemoryShowtimeRepository showtimes = new InMemoryShowtimeRepository();
    private final Showtime showtime = scheduleAndSave();
    private final ShowtimeSeat firstSeat = showtime.seats().get(0);
    private final ShowtimeSeat secondSeat = showtime.seats().get(1);

    @Test
    void holdsTheSeatsForTheReservation() {
        UUID reservationId = UUID.randomUUID();

        holdAt(ONE_HOUR_BEFORE, List.of(firstSeat.id(), secondSeat.id()), reservationId);

        assertThat(firstSeat.status()).isEqualTo(ShowtimeSeatStatus.HELD);
        assertThat(secondSeat.reservationId()).contains(reservationId);
    }

    @Test
    void rejectsAnUnknownShowtime() {
        UUID unknownShowtimeId = UUID.randomUUID();
        HoldShowtimeSeatsCommand command =
                new HoldShowtimeSeatsCommand(unknownShowtimeId, List.of(firstSeat.id()), UUID.randomUUID());

        assertThatThrownBy(() -> serviceAt(ONE_HOUR_BEFORE).hold(command))
                .isInstanceOf(ShowtimeNotFoundException.class);
    }

    @Test
    void rejectsSeatsAlreadyHeldByAnotherReservation() {
        holdAt(ONE_HOUR_BEFORE, List.of(firstSeat.id()), UUID.randomUUID());

        assertThatThrownBy(() -> holdAt(ONE_HOUR_BEFORE, List.of(secondSeat.id(), firstSeat.id()), UUID.randomUUID()))
                .isInstanceOf(SeatUnavailableException.class);
        assertThat(secondSeat.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
    }

    @Test
    void rejectsHoldsAfterTheShowtimeStarts() {
        assertThatThrownBy(() -> holdAt(NINE_PM, List.of(firstSeat.id()), UUID.randomUUID()))
                .isInstanceOf(SalesClosedException.class);
    }

    private void holdAt(Instant now, List<UUID> showtimeSeatIds, UUID reservationId) {
        serviceAt(now).hold(new HoldShowtimeSeatsCommand(showtime.id(), showtimeSeatIds, reservationId));
    }

    private HoldShowtimeSeatsService serviceAt(Instant now) {
        return new HoldShowtimeSeatsService(showtimes, Clock.fixed(now, ZoneOffset.UTC));
    }

    private Showtime scheduleAndSave() {
        Room room = new RoomLayoutParser().parse("Sala 1", "A  SS");
        Showtime scheduled = Showtime.schedule(UUID.randomUUID(), Duration.ofMinutes(120), room, NINE_PM,
                ShowtimeFormat.TWO_D, AudioType.SUBTITLED, Money.ofCents(3600));
        showtimes.save(scheduled);
        return scheduled;
    }
}
