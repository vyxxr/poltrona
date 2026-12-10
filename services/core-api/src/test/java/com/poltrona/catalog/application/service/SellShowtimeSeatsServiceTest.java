package com.poltrona.catalog.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.catalog.application.port.in.SellShowtimeSeatsCommand;
import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.catalog.domain.model.AudioType;
import com.poltrona.catalog.domain.model.Room;
import com.poltrona.catalog.domain.model.RoomLayoutParser;
import com.poltrona.catalog.domain.model.Showtime;
import com.poltrona.catalog.domain.model.ShowtimeFormat;
import com.poltrona.catalog.domain.model.ShowtimeSeat;
import com.poltrona.catalog.domain.model.ShowtimeSeatStatus;
import com.poltrona.shared.domain.Money;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SellShowtimeSeatsServiceTest {

    private static final Instant NINE_PM = Instant.parse("2026-12-20T21:00:00Z");
    private static final Instant ONE_HOUR_BEFORE = NINE_PM.minusSeconds(60 * 60);

    private final InMemoryShowtimeRepository showtimes = new InMemoryShowtimeRepository();
    private final SellShowtimeSeatsService service = new SellShowtimeSeatsService(showtimes);
    private final Showtime showtime = scheduleAndSave();
    private final ShowtimeSeat seat = showtime.seats().get(0);

    @Test
    void marksTheReservationSeatsAsSold() {
        UUID reservationId = UUID.randomUUID();
        showtime.hold(List.of(seat.id()), reservationId, ONE_HOUR_BEFORE);

        service.sell(new SellShowtimeSeatsCommand(showtime.id(), reservationId));

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.SOLD);
    }

    @Test
    void rejectsAnUnknownShowtime() {
        SellShowtimeSeatsCommand command = new SellShowtimeSeatsCommand(UUID.randomUUID(), UUID.randomUUID());

        assertThatThrownBy(() -> service.sell(command))
                .isInstanceOf(ShowtimeNotFoundException.class);
    }

    private Showtime scheduleAndSave() {
        Room room = new RoomLayoutParser().parse("Sala 1", "A  SS");
        Showtime scheduled = Showtime.schedule(UUID.randomUUID(), Duration.ofMinutes(120), room, NINE_PM,
                ShowtimeFormat.TWO_D, AudioType.SUBTITLED, Money.ofCents(3600));
        showtimes.save(scheduled);
        return scheduled;
    }
}
