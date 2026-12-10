package com.poltrona.reservation.adapter.out.catalog;

import com.poltrona.catalog.application.port.in.ReleaseShowtimeSeatsCommand;
import com.poltrona.catalog.application.port.in.ReleaseShowtimeSeatsUseCase;
import com.poltrona.reservation.application.port.out.SeatReleasePort;
import java.util.UUID;

public class CatalogSeatReleaseAdapter implements SeatReleasePort {

    private final ReleaseShowtimeSeatsUseCase releaseShowtimeSeats;

    public CatalogSeatReleaseAdapter(ReleaseShowtimeSeatsUseCase releaseShowtimeSeats) {
        this.releaseShowtimeSeats = releaseShowtimeSeats;
    }

    @Override
    public void release(UUID showtimeId, UUID reservationId) {
        releaseShowtimeSeats.release(new ReleaseShowtimeSeatsCommand(showtimeId, reservationId));
    }
}
