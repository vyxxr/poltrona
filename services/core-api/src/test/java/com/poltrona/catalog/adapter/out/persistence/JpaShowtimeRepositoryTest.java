package com.poltrona.catalog.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.PostgresTestConfiguration;
import com.poltrona.catalog.domain.model.AudioType;
import com.poltrona.catalog.domain.model.Room;
import com.poltrona.catalog.domain.model.Seat;
import com.poltrona.catalog.domain.model.SeatType;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import({PostgresTestConfiguration.class, JpaShowtimeRepository.class})
class JpaShowtimeRepositoryTest {

    private static final Instant NINE_PM = Instant.parse("2026-12-20T21:00:00Z");

    @Autowired
    private JpaShowtimeRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void savesAndLoadsAShowtimeWithItsSeats() {
        Showtime showtime = scheduleShowtime();

        repository.save(showtime);
        entityManager.flush();
        entityManager.clear();

        Showtime loaded = repository.findById(showtime.id()).orElseThrow();
        assertThat(loaded).usingRecursiveComparison().isEqualTo(showtime);
    }

    @Test
    void savesTheNewStatusOfTheSeats() {
        Showtime showtime = scheduleShowtime();
        repository.save(showtime);
        UUID reservationId = UUID.randomUUID();
        ShowtimeSeat seat = showtime.seats().get(0);

        showtime.hold(List.of(seat.id()), reservationId, NINE_PM.minusSeconds(3600));
        repository.save(showtime);
        entityManager.flush();
        entityManager.clear();

        ShowtimeSeat loadedSeat = repository.findById(showtime.id()).orElseThrow().seats().stream()
                .filter(candidate -> candidate.id().equals(seat.id()))
                .findFirst().orElseThrow();
        assertThat(loadedSeat.status()).isEqualTo(ShowtimeSeatStatus.HELD);
        assertThat(loadedSeat.reservationId()).contains(reservationId);
    }

    @Test
    void doesNotFindAnUnknownShowtime() {
        assertThat(repository.findById(UUID.randomUUID())).isEmpty();
    }

    private Showtime scheduleShowtime() {
        UUID movieId = insertMovie();
        Room room = insertRoomWithTwoSeats();
        return Showtime.schedule(movieId, Duration.ofMinutes(120), room, NINE_PM,
                ShowtimeFormat.TWO_D, AudioType.SUBTITLED, Money.ofCents(3600));
    }

    private UUID insertMovie() {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO movie (id, tmdb_id, title, runtime_minutes, in_theaters) VALUES (?, ?, ?, ?, ?)",
                id, Math.abs(id.getMostSignificantBits()), "Movie", 120, true);
        return id;
    }

    private Room insertRoomWithTwoSeats() {
        UUID cinemaId = UUID.randomUUID();
        UUID roomId = UUID.randomUUID();
        jdbc.update("INSERT INTO cinema (id, name, city, address) VALUES (?, ?, ?, ?)",
                cinemaId, "Cine Centro", "São Paulo", "Rua A, 1");
        jdbc.update("INSERT INTO room (id, cinema_id, name, grid_rows, grid_columns) VALUES (?, ?, ?, ?, ?)",
                roomId, cinemaId, "Sala 1", 1, 2);
        List<Seat> seats = List.of(
                new Seat(UUID.randomUUID(), "A", 1, 1, 1, SeatType.STANDARD),
                new Seat(UUID.randomUUID(), "A", 2, 1, 2, SeatType.WHEELCHAIR));
        for (Seat seat : seats) {
            jdbc.update("""
                    INSERT INTO seat (id, room_id, row_label, number, grid_row, grid_column, type)
                    VALUES (?, ?, ?, ?, ?, ?, ?)""",
                    seat.id(), roomId, seat.row(), seat.number(), seat.gridRow(), seat.gridColumn(),
                    seat.type().name());
        }
        return new Room(roomId, "Sala 1", 1, 2, seats);
    }
}
