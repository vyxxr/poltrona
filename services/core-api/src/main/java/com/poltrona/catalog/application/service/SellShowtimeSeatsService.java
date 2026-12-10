package com.poltrona.catalog.application.service;

import com.poltrona.catalog.application.port.in.SellShowtimeSeatsCommand;
import com.poltrona.catalog.application.port.in.SellShowtimeSeatsUseCase;
import com.poltrona.catalog.application.port.out.ShowtimeRepository;
import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.catalog.domain.model.Showtime;

public class SellShowtimeSeatsService implements SellShowtimeSeatsUseCase {

    private final ShowtimeRepository showtimes;

    public SellShowtimeSeatsService(ShowtimeRepository showtimes) {
        this.showtimes = showtimes;
    }

    @Override
    public void sell(SellShowtimeSeatsCommand command) {
        Showtime showtime = showtimes.findById(command.showtimeId())
                .orElseThrow(() -> new ShowtimeNotFoundException(command.showtimeId()));
        showtime.sellSeatsOf(command.reservationId());
        showtimes.save(showtime);
    }
}
