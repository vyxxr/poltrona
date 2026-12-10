package com.poltrona.payment.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.payment.adapter.out.gateway.fake.FakePaymentGateway;
import com.poltrona.payment.application.port.in.StartPaymentCommand;
import com.poltrona.payment.application.port.out.PaymentSession;
import com.poltrona.payment.application.port.out.ReservationAmountPort;
import com.poltrona.payment.domain.model.Payment;
import com.poltrona.payment.domain.model.PaymentStatus;
import com.poltrona.shared.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StartPaymentServiceTest {

    private static final Money TOTAL = Money.ofCents(5400);

    private final UUID buyerId = UUID.randomUUID();
    private final UUID reservationId = UUID.randomUUID();
    private final InMemoryPaymentRepository payments = new InMemoryPaymentRepository();
    private final FakePaymentGateway gateway = new FakePaymentGateway();

    @Test
    void createsAPaymentForTheReservationTotal() {
        PaymentSession session = start(payableFor(TOTAL));

        Payment payment = payments.findByReservationId(reservationId).orElseThrow();
        assertThat(payment.amount()).isEqualTo(TOTAL);
        assertThat(payment.status()).isEqualTo(PaymentStatus.CREATED);
        assertThat(payment.provider()).isEqualTo("fake");
        assertThat(payment.externalReference()).isEqualTo(session.externalReference());
    }

    @Test
    void startingAgainReusesTheSamePayment() {
        PaymentSession first = start(payableFor(TOTAL));
        PaymentSession second = start(payableFor(TOTAL));

        assertThat(second).isEqualTo(first);
        assertThat(payments.count()).isEqualTo(1);
    }

    @Test
    void doesNotChargeAReservationThatCannotBePaid() {
        ReservationAmountPort notPayable = (buyer, reservation) -> {
            throw new IllegalStateException("not payable");
        };

        assertThatThrownBy(() -> start(notPayable)).isInstanceOf(IllegalStateException.class);
        assertThat(payments.count()).isZero();
    }

    private PaymentSession start(ReservationAmountPort reservations) {
        return new StartPaymentService(reservations, payments, gateway)
                .start(new StartPaymentCommand(buyerId, reservationId));
    }

    private ReservationAmountPort payableFor(Money amount) {
        return (buyer, reservation) -> amount;
    }
}
