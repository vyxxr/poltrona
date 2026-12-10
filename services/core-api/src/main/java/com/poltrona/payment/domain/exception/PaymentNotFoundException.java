package com.poltrona.payment.domain.exception;

public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(String externalReference) {
        super("Payment " + externalReference + " not found");
    }
}
