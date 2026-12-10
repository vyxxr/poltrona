package com.poltrona.payment.application.port.in;

import com.poltrona.payment.domain.model.PaymentStatus;

/** ADR 0013: what every provider's webhook is translated into. */
public record PaymentNotification(String provider, String eventId, String externalReference, PaymentStatus status) {
}
