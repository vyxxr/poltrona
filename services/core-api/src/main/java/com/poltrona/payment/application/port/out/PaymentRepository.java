package com.poltrona.payment.application.port.out;

import com.poltrona.payment.domain.model.Payment;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository {

    void save(Payment payment);

    Optional<Payment> findByReservationId(UUID reservationId);

    Optional<Payment> findByExternalReference(String externalReference);
}
