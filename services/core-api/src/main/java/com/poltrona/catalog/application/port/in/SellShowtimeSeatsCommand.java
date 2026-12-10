package com.poltrona.catalog.application.port.in;

import java.util.UUID;

public record SellShowtimeSeatsCommand(UUID showtimeId, UUID reservationId) {
}
