package com.poltrona.reservation.adapter.out.catalog;

import com.poltrona.catalog.application.port.in.HoldShowtimeSeatsCommand;
import com.poltrona.catalog.application.port.in.HoldShowtimeSeatsUseCase;
import com.poltrona.reservation.application.port.out.SeatHoldPort;
import java.util.List;
import java.util.UUID;

public class CatalogSeatHoldAdapter implements SeatHoldPort {

    private final HoldShowtimeSeatsUseCase holdShowtimeSeats;

    public CatalogSeatHoldAdapter(HoldShowtimeSeatsUseCase holdShowtimeSeats) {
        this.holdShowtimeSeats = holdShowtimeSeats;
    }

    @Override
    public void hold(UUID showtimeId, List<UUID> showtimeSeatIds, UUID reservationId) {
        holdShowtimeSeats.hold(new HoldShowtimeSeatsCommand(showtimeId, showtimeSeatIds, reservationId));
    }
}
