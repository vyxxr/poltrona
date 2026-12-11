package com.poltrona.catalog.adapter.out.persistence.seed;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.PostgresTestConfiguration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@DataJpaTest
@Import(PostgresTestConfiguration.class)
class SeedCinemasAndRoomsTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seedsTheCinemasAndTheirRooms() {
        assertThat(count("SELECT count(*) FROM cinema")).isEqualTo(2);
        assertThat(count("SELECT count(*) FROM room")).isEqualTo(5);
    }

    @Test
    void createsTheSeatsOfEachRoomFromItsLayout() {
        assertThat(count("SELECT count(*) FROM seat")).isEqualTo(156 + 96 + 50 + 96 + 50);

        Map<String, Object> largeRoom = jdbc.queryForMap("""
                SELECT r.grid_rows, r.grid_columns, count(s.id) AS seats
                FROM room r JOIN cinema c ON c.id = r.cinema_id JOIN seat s ON s.room_id = r.id
                WHERE c.name = 'Cine Centro' AND r.name = 'Sala 1'
                GROUP BY r.grid_rows, r.grid_columns""");
        assertThat(largeRoom).containsEntry("grid_rows", 10).containsEntry("grid_columns", 18)
                .containsEntry("seats", 156L);
    }

    @Test
    void everyRoomHasWheelchairAndCompanionSeats() {
        assertThat(count("""
                SELECT count(*) FROM room r
                WHERE NOT EXISTS (SELECT 1 FROM seat s WHERE s.room_id = r.id AND s.type = 'WHEELCHAIR')
                   OR NOT EXISTS (SELECT 1 FROM seat s WHERE s.room_id = r.id AND s.type = 'COMPANION')"""))
                .isZero();
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
