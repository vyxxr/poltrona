package com.poltrona.catalog.application.service;

import com.poltrona.catalog.application.port.out.ShowtimeRepository;
import com.poltrona.catalog.domain.model.Showtime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class InMemoryShowtimeRepository implements ShowtimeRepository {

    private final Map<UUID, Showtime> showtimes = new HashMap<>();

    @Override
    public Optional<Showtime> findById(UUID id) {
        return Optional.ofNullable(showtimes.get(id));
    }

    @Override
    public void save(Showtime showtime) {
        showtimes.put(showtime.id(), showtime);
    }
}
