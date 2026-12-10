package com.poltrona.catalog.application.port.in;

import java.util.List;
import java.util.UUID;

public record HoldShowtimeSeatsCommand(UUID showtimeId, List<UUID> showtimeSeatIds, UUID reservationId) {

    public HoldShowtimeSeatsCommand {
        showtimeSeatIds = List.copyOf(showtimeSeatIds);
    }
}
