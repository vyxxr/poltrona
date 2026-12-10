package com.poltrona.catalog.application.port.out;

import com.poltrona.catalog.domain.model.Showtime;
import java.util.Optional;
import java.util.UUID;

public interface ShowtimeRepository {

    Optional<Showtime> findById(UUID id);

    void save(Showtime showtime);
}
