package com.poltrona.payment.application.port.in;

import java.util.UUID;

public record StartPaymentCommand(UUID buyerId, UUID reservationId) {
}
