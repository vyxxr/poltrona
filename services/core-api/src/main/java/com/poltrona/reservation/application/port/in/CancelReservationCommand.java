package com.poltrona.reservation.application.port.in;

import java.util.UUID;

public record CancelReservationCommand(UUID buyerId, UUID reservationId) {
}
