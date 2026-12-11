package com.poltrona.payment.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {

    Optional<PaymentEntity> findByReservationId(UUID reservationId);

    Optional<PaymentEntity> findByExternalReference(String externalReference);
}
