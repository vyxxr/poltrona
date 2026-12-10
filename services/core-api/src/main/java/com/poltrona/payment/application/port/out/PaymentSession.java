package com.poltrona.payment.application.port.out;

import java.util.Map;

/** {@code clientData} is what the provider's frontend component needs (e.g. Stripe's client secret), passed through as is. */
public record PaymentSession(String externalReference, String provider, Map<String, String> clientData) {

    public PaymentSession {
        clientData = Map.copyOf(clientData);
    }
}
