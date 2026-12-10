package com.poltrona.reservation.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.catalog.application.port.in.SellShowtimeSeatsCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CatalogSeatSaleAdapterTest {

    @Test
    void asksTheCatalogToSellTheSeats() {
        List<SellShowtimeSeatsCommand> received = new ArrayList<>();
        CatalogSeatSaleAdapter adapter = new CatalogSeatSaleAdapter(received::add);
        UUID showtimeId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();

        adapter.sell(showtimeId, reservationId);

        assertThat(received).containsExactly(new SellShowtimeSeatsCommand(showtimeId, reservationId));
    }
}
