package com.poltrona.payment.adapter.out.gateway.fake;

import com.poltrona.payment.application.port.out.PaymentGateway;
import com.poltrona.payment.application.port.out.PaymentRequest;
import com.poltrona.payment.application.port.out.PaymentSession;
import com.poltrona.payment.domain.model.PaymentStatus;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** In-memory gateway for running without a Stripe key and for tests. {@link #authorize} plays the buyer's card. */
public class FakePaymentGateway implements PaymentGateway {

    private static final String PROVIDER = "fake";

    private final Map<String, PaymentSession> sessionByIdempotencyKey = new HashMap<>();
    private final Map<String, PaymentStatus> statusByReference = new HashMap<>();

    @Override
    public PaymentSession start(PaymentRequest request) {
        return sessionByIdempotencyKey.computeIfAbsent(request.idempotencyKey(), key -> newSession());
    }

    private PaymentSession newSession() {
        String externalReference = "fake_" + UUID.randomUUID();
        statusByReference.put(externalReference, PaymentStatus.CREATED);
        return new PaymentSession(externalReference, PROVIDER, Map.of());
    }

    @Override
    public PaymentStatus fetchStatus(String externalReference) {
        return statusOf(externalReference);
    }

    @Override
    public void capture(String externalReference, String idempotencyKey) {
        PaymentStatus status = statusOf(externalReference);
        if (status == PaymentStatus.CAPTURED) {
            return;
        }
        requireStatus(externalReference, status, PaymentStatus.AUTHORIZED);
        statusByReference.put(externalReference, PaymentStatus.CAPTURED);
    }

    @Override
    public void cancel(String externalReference) {
        PaymentStatus status = statusOf(externalReference);
        if (status == PaymentStatus.CAPTURED) {
            throw new IllegalStateException("Payment " + externalReference + " is already captured");
        }
        statusByReference.put(externalReference, PaymentStatus.CANCELLED);
    }

    @Override
    public String provider() {
        return PROVIDER;
    }

    /** Stands in for the buyer confirming the card in the frontend. A cancelled payment refuses it, like Stripe. */
    public void authorize(String externalReference) {
        requireStatus(externalReference, statusOf(externalReference), PaymentStatus.CREATED);
        statusByReference.put(externalReference, PaymentStatus.AUTHORIZED);
    }

    private PaymentStatus statusOf(String externalReference) {
        PaymentStatus status = statusByReference.get(externalReference);
        if (status == null) {
            throw new IllegalArgumentException("Unknown payment " + externalReference);
        }
        return status;
    }

    private static void requireStatus(String externalReference, PaymentStatus actual, PaymentStatus expected) {
        if (actual != expected) {
            throw new IllegalStateException("Payment " + externalReference + " is " + actual + ", expected " + expected);
        }
    }
}
