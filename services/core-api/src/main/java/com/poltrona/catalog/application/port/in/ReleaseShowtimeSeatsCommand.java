package com.poltrona.catalog.application.port.in;

import java.util.UUID;

public record ReleaseShowtimeSeatsCommand(UUID showtimeId, UUID reservationId) {
}
