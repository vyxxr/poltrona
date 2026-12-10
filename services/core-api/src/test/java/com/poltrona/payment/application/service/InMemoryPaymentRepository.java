package com.poltrona.payment.application.service;

import com.poltrona.payment.application.port.out.PaymentRepository;
import com.poltrona.payment.domain.model.Payment;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<UUID, Payment> paymentByReservation = new HashMap<>();

    @Override
    public void save(Payment payment) {
        paymentByReservation.put(payment.reservationId(), payment);
    }

    @Override
    public Optional<Payment> findByReservationId(UUID reservationId) {
        return Optional.ofNullable(paymentByReservation.get(reservationId));
    }

    @Override
    public Optional<Payment> findByExternalReference(String externalReference) {
        return paymentByReservation.values().stream()
                .filter(payment -> payment.externalReference().equals(externalReference))
                .findFirst();
    }

    int count() {
        return paymentByReservation.size();
    }
}
