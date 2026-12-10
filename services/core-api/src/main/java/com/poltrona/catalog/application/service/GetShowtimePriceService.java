package com.poltrona.catalog.application.service;

import com.poltrona.catalog.application.port.in.GetShowtimePriceUseCase;
import com.poltrona.catalog.application.port.out.ShowtimeRepository;
import com.poltrona.catalog.domain.exception.ShowtimeNotFoundException;
import com.poltrona.shared.domain.Money;
import java.util.UUID;

public class GetShowtimePriceService implements GetShowtimePriceUseCase {

    private final ShowtimeRepository showtimes;

    public GetShowtimePriceService(ShowtimeRepository showtimes) {
        this.showtimes = showtimes;
    }

    @Override
    public Money fullPriceOf(UUID showtimeId) {
        return showtimes.findById(showtimeId)
                .orElseThrow(() -> new ShowtimeNotFoundException(showtimeId))
                .price();
    }
}
