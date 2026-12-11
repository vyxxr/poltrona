package com.poltrona.catalog.adapter.out.persistence.seed;

import com.poltrona.catalog.domain.model.Room;
import com.poltrona.catalog.domain.model.RoomLayoutParser;
import com.poltrona.catalog.domain.model.Seat;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

/**
 * ADR 0015: there is no admin panel, so cinemas and rooms come from this seed. Room layouts are text
 * files (ADR 0017) turned into seats by the domain's parser. Like any migration, it runs once per database.
 */
public class V4__SeedCinemasAndRooms extends BaseJavaMigration {

    private static final String LAYOUTS = "/db/seed/rooms/";

    private static final List<SeedCinema> CINEMAS = List.of(
            new SeedCinema("Cine Centro", "São Paulo", "Rua do Cinema, 100", List.of(
                    new SeedRoom("Sala 1", "large.txt"),
                    new SeedRoom("Sala 2", "medium.txt"),
                    new SeedRoom("Sala 3", "small.txt"))),
            new SeedCinema("Cine Bairro", "Campinas", "Avenida das Telas, 200", List.of(
                    new SeedRoom("Sala 1", "medium.txt"),
                    new SeedRoom("Sala 2", "small.txt"))));

    private final RoomLayoutParser parser = new RoomLayoutParser();

    @Override
    public void migrate(Context context) throws IOException {
        JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(context.getConnection(), true));
        for (SeedCinema cinema : CINEMAS) {
            UUID cinemaId = insertCinema(jdbc, cinema);
            for (SeedRoom seedRoom : cinema.rooms()) {
                Room room = parser.parse(seedRoom.name(), readLayout(seedRoom.layoutFile()));
                insertRoom(jdbc, cinemaId, room);
            }
        }
    }

    private static UUID insertCinema(JdbcTemplate jdbc, SeedCinema cinema) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO cinema (id, name, city, address) VALUES (?, ?, ?, ?)",
                id, cinema.name(), cinema.city(), cinema.address());
        return id;
    }

    private static void insertRoom(JdbcTemplate jdbc, UUID cinemaId, Room room) {
        jdbc.update("INSERT INTO room (id, cinema_id, name, grid_rows, grid_columns) VALUES (?, ?, ?, ?, ?)",
                room.id(), cinemaId, room.name(), room.gridRows(), room.gridColumns());
        for (Seat seat : room.seats()) {
            jdbc.update("""
                    INSERT INTO seat (id, room_id, row_label, number, grid_row, grid_column, type)
                    VALUES (?, ?, ?, ?, ?, ?, ?)""",
                    seat.id(), room.id(), seat.row(), seat.number(), seat.gridRow(), seat.gridColumn(),
                    seat.type().name());
        }
    }

    private static String readLayout(String file) throws IOException {
        try (InputStream layout = V4__SeedCinemasAndRooms.class.getResourceAsStream(LAYOUTS + file)) {
            if (layout == null) {
                throw new IOException("Room layout not found: " + LAYOUTS + file);
            }
            return new String(layout.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private record SeedCinema(String name, String city, String address, List<SeedRoom> rooms) {
    }

    private record SeedRoom(String name, String layoutFile) {
    }
}
