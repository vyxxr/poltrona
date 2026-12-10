package com.poltrona.payment.application.port.out;

import com.poltrona.shared.domain.Money;
import java.util.UUID;

public record PaymentRequest(UUID reservationId, Money amount, String idempotencyKey) {
}
