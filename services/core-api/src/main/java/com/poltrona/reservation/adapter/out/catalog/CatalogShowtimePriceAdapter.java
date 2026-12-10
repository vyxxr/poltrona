package com.poltrona.reservation.adapter.out.catalog;

import com.poltrona.catalog.application.port.in.GetShowtimePriceUseCase;
import com.poltrona.reservation.application.port.out.ShowtimePricePort;
import com.poltrona.shared.domain.Money;
import java.util.UUID;

public class CatalogShowtimePriceAdapter implements ShowtimePricePort {

    private final GetShowtimePriceUseCase getShowtimePrice;

    public CatalogShowtimePriceAdapter(GetShowtimePriceUseCase getShowtimePrice) {
        this.getShowtimePrice = getShowtimePrice;
    }

    @Override
    public Money fullPriceOf(UUID showtimeId) {
        return getShowtimePrice.fullPriceOf(showtimeId);
    }
}
