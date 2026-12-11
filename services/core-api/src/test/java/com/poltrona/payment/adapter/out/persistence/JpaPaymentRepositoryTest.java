package com.poltrona.payment.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.PostgresTestConfiguration;
import com.poltrona.payment.domain.model.Payment;
import com.poltrona.payment.domain.model.PaymentStatus;
import com.poltrona.shared.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

@DataJpaTest
@Import({PostgresTestConfiguration.class, JpaPaymentRepository.class})
class JpaPaymentRepositoryTest {

    @Autowired
    private JpaPaymentRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private final Payment payment = Payment.create(UUID.randomUUID(), "fake", "fake_" + UUID.randomUUID(),
            Money.ofCents(5400));

    @Test
    void findsAPaymentByItsReservation() {
        saveAndClear(payment);

        Payment loaded = repository.findByReservationId(payment.reservationId()).orElseThrow();
        assertThat(loaded).usingRecursiveComparison().isEqualTo(payment);
    }

    @Test
    void findsAPaymentByItsReferenceAtTheProvider() {
        saveAndClear(payment);

        Payment loaded = repository.findByExternalReference(payment.externalReference()).orElseThrow();
        assertThat(loaded).usingRecursiveComparison().isEqualTo(payment);
    }

    @Test
    void savesTheNewStatus() {
        saveAndClear(payment);

        payment.authorize();
        payment.capture();
        saveAndClear(payment);

        assertThat(repository.findByReservationId(payment.reservationId()).orElseThrow().status())
                .isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void doesNotFindUnknownPayments() {
        assertThat(repository.findByReservationId(UUID.randomUUID())).isEmpty();
        assertThat(repository.findByExternalReference("fake_unknown")).isEmpty();
    }

    private void saveAndClear(Payment payment) {
        repository.save(payment);
        entityManager.flush();
        entityManager.clear();
    }
}
