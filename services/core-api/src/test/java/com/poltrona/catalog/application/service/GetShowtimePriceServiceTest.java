package com.poltrona.catalog.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.catalog.domain.model.AudioType;
import com.poltrona.catalog.domain.model.Room;
import com.poltrona.catalog.domain.model.RoomLayoutParser;
import com.poltrona.catalog.domain.model.Showtime;
import com.poltrona.catalog.domain.model.ShowtimeFormat;
import com.poltrona.shared.domain.Money;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GetShowtimePriceServiceTest {

    private final InMemoryShowtimeRepository showtimes = new InMemoryShowtimeRepository();
    private final GetShowtimePriceService service = new GetShowtimePriceService(showtimes);

    @Test
    void returnsTheFullPriceOfTheShowtime() {
        Showtime showtime = scheduleAndSave(Money.ofCents(3600));

        assertThat(service.fullPriceOf(showtime.id())).isEqualTo(Money.ofCents(3600));
    }

    @Test
    void rejectsAnUnknownShowtime() {
        assertThatThrownBy(() -> service.fullPriceOf(UUID.randomUUID()))
                .isInstanceOf(ShowtimeNotFoundException.class);
    }

    private Showtime scheduleAndSave(Money price) {
        Room room = new RoomLayoutParser().parse("Sala 1", "A  SS");
        Showtime showtime = Showtime.schedule(UUID.randomUUID(), Duration.ofMinutes(120), room,
                Instant.parse("2026-12-20T21:00:00Z"), ShowtimeFormat.TWO_D, AudioType.SUBTITLED, price);
        showtimes.save(showtime);
        return showtime;
    }
}
