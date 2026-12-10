package com.poltrona.catalog.application.service;

import com.poltrona.catalog.application.port.in.HoldShowtimeSeatsCommand;
import com.poltrona.catalog.application.port.in.HoldShowtimeSeatsUseCase;
import com.poltrona.catalog.application.port.out.ShowtimeRepository;
import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.catalog.domain.model.Showtime;
import java.time.Clock;

public class HoldShowtimeSeatsService implements HoldShowtimeSeatsUseCase {

    private final ShowtimeRepository showtimes;
    private final Clock clock;

    public HoldShowtimeSeatsService(ShowtimeRepository showtimes, Clock clock) {
        this.showtimes = showtimes;
        this.clock = clock;
    }

    @Override
    public void hold(HoldShowtimeSeatsCommand command) {
        Showtime showtime = showtimes.findById(command.showtimeId())
                .orElseThrow(() -> new ShowtimeNotFoundException(command.showtimeId()));
        showtime.hold(command.showtimeSeatIds(), command.reservationId(), clock.instant());
        showtimes.save(showtime);
    }
}
