package com.poltrona.payment.domain.model;

import com.poltrona.payment.domain.exception.PaymentStatusException;
import com.poltrona.shared.domain.Money;
import java.util.List;
import java.util.UUID;

/** A charge for a reservation at the payment gateway. States follow docs/04-domain.md. */
public class Payment {

    private final UUID id;
    private final UUID reservationId;
    private final String provider;
    private final String externalReference;
    private final Money amount;
    private PaymentStatus status;

    private Payment(UUID id, UUID reservationId, String provider, String externalReference, Money amount,
                    PaymentStatus status) {
        this.id = id;
        this.reservationId = reservationId;
        this.provider = provider;
        this.externalReference = externalReference;
        this.amount = amount;
        this.status = status;
    }

    public static Payment create(UUID reservationId, String provider, String externalReference, Money amount) {
        return new Payment(UUID.randomUUID(), reservationId, provider, externalReference, amount,
                PaymentStatus.CREATED);
    }

    /** Rebuilds a payment as it was saved. */
    public static Payment restore(UUID id, UUID reservationId, String provider, String externalReference,
                                  Money amount, PaymentStatus status) {
        return new Payment(id, reservationId, provider, externalReference, amount, status);
    }

    public void decline() {
        moveTo(PaymentStatus.DECLINED, PaymentStatus.CREATED);
    }

    /** BR13: after a decline the buyer can try another card on the same payment. */
    public void retry() {
        moveTo(PaymentStatus.CREATED, PaymentStatus.DECLINED);
    }

    public void authorize() {
        moveTo(PaymentStatus.AUTHORIZED, PaymentStatus.CREATED);
    }

    public void capture() {
        moveTo(PaymentStatus.CAPTURED, PaymentStatus.AUTHORIZED);
    }

    public void cancel() {
        moveTo(PaymentStatus.CANCELLED, PaymentStatus.CREATED, PaymentStatus.DECLINED, PaymentStatus.AUTHORIZED);
    }

    private void moveTo(PaymentStatus next, PaymentStatus... allowedFrom) {
        if (!List.of(allowedFrom).contains(status)) {
            throw new PaymentStatusException("Payment " + id + " cannot go from " + status + " to " + next);
        }
        status = next;
    }

    public UUID id() {
        return id;
    }

    public UUID reservationId() {
        return reservationId;
    }

    public String provider() {
        return provider;
    }

    public String externalReference() {
        return externalReference;
    }

    public Money amount() {
        return amount;
    }

    public PaymentStatus status() {
        return status;
    }
}
