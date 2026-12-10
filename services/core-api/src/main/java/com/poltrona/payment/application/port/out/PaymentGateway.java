package com.poltrona.payment.application.port.out;

import com.poltrona.payment.domain.model.PaymentStatus;

/** ADR 0013: the only way to reach a payment provider, with the system's own types. */
public interface PaymentGateway {

    /** Creates the charge at the provider. The same idempotency key returns the same session. */
    PaymentSession start(PaymentRequest request);

    /** BR10: the provider is the source of truth for the payment status. */
    PaymentStatus fetchStatus(String externalReference);

    void capture(String externalReference, String idempotencyKey);

    /** Cancels the charge or authorization, if not yet captured. */
    void cancel(String externalReference);

    /** Provider identifier: "stripe", "fake"... */
    String provider();
}
