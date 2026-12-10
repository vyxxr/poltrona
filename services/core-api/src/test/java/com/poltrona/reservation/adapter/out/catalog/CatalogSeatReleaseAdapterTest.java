package com.poltrona.reservation.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.catalog.application.port.in.ReleaseShowtimeSeatsCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CatalogSeatReleaseAdapterTest {

    @Test
    void asksTheCatalogToReleaseTheSeats() {
        List<ReleaseShowtimeSeatsCommand> received = new ArrayList<>();
        CatalogSeatReleaseAdapter adapter = new CatalogSeatReleaseAdapter(received::add);
        UUID showtimeId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        adapter.release(showtimeId, reservationId);

        assertThat(received).containsExactly(new ReleaseShowtimeSeatsCommand(showtimeId, reservationId));
    }
}
