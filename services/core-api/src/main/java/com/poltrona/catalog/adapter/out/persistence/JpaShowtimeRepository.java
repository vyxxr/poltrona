package com.poltrona.catalog.adapter.out.persistence;

import com.poltrona.catalog.application.port.out.ShowtimeRepository;
import com.poltrona.catalog.domain.model.Showtime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaShowtimeRepository implements ShowtimeRepository {

    private final ShowtimeJpaRepository showtimes;

    public JpaShowtimeRepository(ShowtimeJpaRepository showtimes) {
        this.showtimes = showtimes;
    }

    @Override
    public Optional<Showtime> findById(UUID id) {
        return showtimes.findById(id).map(ShowtimeEntity::toDomain);
    }

    @Override
    public void save(Showtime showtime) {
        showtimes.save(ShowtimeEntity.from(showtime));
    }
}
