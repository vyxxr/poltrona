package com.poltrona.reservation.adapter.out.catalog;

import com.poltrona.catalog.application.port.in.SellShowtimeSeatsCommand;
import com.poltrona.catalog.application.port.in.SellShowtimeSeatsUseCase;
import com.poltrona.reservation.application.port.out.SeatSalePort;
import java.util.UUID;

public class CatalogSeatSaleAdapter implements SeatSalePort {

    private final SellShowtimeSeatsUseCase sellShowtimeSeats;

    public CatalogSeatSaleAdapter(SellShowtimeSeatsUseCase sellShowtimeSeats) {
        this.sellShowtimeSeats = sellShowtimeSeats;
    }

    @Override
    public void sell(UUID showtimeId, UUID reservationId) {
        sellShowtimeSeats.sell(new SellShowtimeSeatsCommand(showtimeId, reservationId));
    }
}
