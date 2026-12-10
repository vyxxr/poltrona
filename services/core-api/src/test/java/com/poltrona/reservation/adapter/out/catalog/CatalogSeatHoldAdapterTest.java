package com.poltrona.reservation.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.catalog.application.port.in.HoldShowtimeSeatsCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CatalogSeatHoldAdapterTest {

    @Test
    void asksTheCatalogToHoldTheSeats() {
        List<HoldShowtimeSeatsCommand> received = new ArrayList<>();
        CatalogSeatHoldAdapter adapter = new CatalogSeatHoldAdapter(received::add);
        UUID showtimeId = UUID.randomUUID();
        List<UUID> seatIds = List.of(UUID.randomUUID(), UUID.randomUUID());
        UUID reservationId = UUID.randomUUID();

        adapter.hold(showtimeId, seatIds, reservationId);

        assertThat(received).containsExactly(new HoldShowtimeSeatsCommand(showtimeId, seatIds, reservationId));
    }
}
