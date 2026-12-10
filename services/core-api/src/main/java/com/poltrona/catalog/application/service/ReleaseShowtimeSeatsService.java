package com.poltrona.catalog.application.service;

import com.poltrona.catalog.application.port.in.ReleaseShowtimeSeatsCommand;
import com.poltrona.catalog.application.port.in.ReleaseShowtimeSeatsUseCase;
import com.poltrona.catalog.application.port.out.ShowtimeRepository;
import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.catalog.domain.model.Showtime;

public class ReleaseShowtimeSeatsService implements ReleaseShowtimeSeatsUseCase {

    private final ShowtimeRepository showtimes;

    public ReleaseShowtimeSeatsService(ShowtimeRepository showtimes) {
        this.showtimes = showtimes;
    }

    @Override
    public void release(ReleaseShowtimeSeatsCommand command) {
        Showtime showtime = showtimes.findById(command.showtimeId())
                .orElseThrow(() -> new ShowtimeNotFoundException(command.showtimeId()));
        showtime.releaseSeatsOf(command.reservationId());
        showtimes.save(showtime);
    }
}
