package com.poltrona.payment.adapter.out.persistence;

import com.poltrona.payment.domain.model.Payment;
import com.poltrona.payment.domain.model.PaymentStatus;
import com.poltrona.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "payment")
class PaymentEntity {

    @Id
    private UUID id;

    @Column(name = "reservation_id", nullable = false)
    private UUID reservationId;

    @Column(nullable = false)
    private String provider;

    @Column(name = "external_reference", nullable = false)
    private String externalReference;

    @Column(name = "amount_cents", nullable = false)
    private long amountCents;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    protected PaymentEntity() {
    }

    static PaymentEntity from(Payment payment) {
        PaymentEntity entity = new PaymentEntity();
        entity.id = payment.id();
        entity.reservationId = payment.reservationId();
        entity.provider = payment.provider();
        entity.externalReference = payment.externalReference();
        entity.amountCents = payment.amount().cents();
        entity.status = payment.status();
        return entity;
    }

    Payment toDomain() {
        return Payment.restore(id, reservationId, provider, externalReference, Money.ofCents(amountCents), status);
    }
}
