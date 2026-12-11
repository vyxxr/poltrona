package com.poltrona.payment.adapter.out.persistence;

import com.poltrona.payment.application.port.out.PaymentRepository;
import com.poltrona.payment.domain.model.Payment;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaPaymentRepository implements PaymentRepository {

    private final PaymentJpaRepository payments;

    public JpaPaymentRepository(PaymentJpaRepository payments) {
        this.payments = payments;
    }

    @Override
    public void save(Payment payment) {
        payments.save(PaymentEntity.from(payment));
    }

    @Override
    public Optional<Payment> findByReservationId(UUID reservationId) {
        return payments.findByReservationId(reservationId).map(PaymentEntity::toDomain);
    }

    @Override
    public Optional<Payment> findByExternalReference(String externalReference) {
        return payments.findByExternalReference(externalReference).map(PaymentEntity::toDomain);
    }
}
