package com.poltrona.reservation.adapter.out.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.shared.domain.Money;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CatalogShowtimePriceAdapterTest {

    @Test
    void returnsThePriceFromTheCatalog() {
        UUID showtimeId = UUID.randomUUID();
        Map<UUID, Money> catalogPrices = Map.of(showtimeId, Money.ofCents(3600));
        CatalogShowtimePriceAdapter adapter = new CatalogShowtimePriceAdapter(catalogPrices::get);

        assertThat(adapter.fullPriceOf(showtimeId)).isEqualTo(Money.ofCents(3600));
    }
}
