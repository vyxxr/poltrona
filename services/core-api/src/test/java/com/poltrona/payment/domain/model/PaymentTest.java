package com.poltrona.payment.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.payment.domain.exception.PaymentStatusException;
import com.poltrona.shared.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PaymentTest {

    @Test
    void startsAsCreated() {
        Payment payment = aPayment();

        assertThat(payment.status()).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void isCapturedAfterBeingAuthorized() {
        Payment payment = aPayment();

        payment.authorize();
        payment.capture();

        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void cannotBeCapturedBeforeBeingAuthorized() {
        Payment payment = aPayment();

        assertThatThrownBy(payment::capture).isInstanceOf(PaymentStatusException.class);
    }

    @Test
    void canBeRetriedAfterADecline() {
        Payment payment = aPayment();
        payment.decline();

        payment.retry();
        payment.authorize();

        assertThat(payment.status()).isEqualTo(PaymentStatus.AUTHORIZED);
    }

    @Test
    void canBeCancelledUntilCaptured() {
        Payment created = aPayment();
        Payment declined = aPayment();
        declined.decline();
        Payment authorized = aPayment();
        authorized.authorize();

        created.cancel();
        declined.cancel();
        authorized.cancel();

        assertThat(created.status()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(declined.status()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(authorized.status()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void capturedPaymentCannotBeCancelled() {
        Payment payment = aPayment();
        payment.authorize();
        payment.capture();

        assertThatThrownBy(payment::cancel).isInstanceOf(PaymentStatusException.class);
    }

    @Test
    void cancelledPaymentNeverChanges() {
        Payment payment = aPayment();
        payment.cancel();

        assertThatThrownBy(payment::authorize).isInstanceOf(PaymentStatusException.class);
        assertThatThrownBy(payment::retry).isInstanceOf(PaymentStatusException.class);
    }

    private static Payment aPayment() {
        return Payment.create(UUID.randomUUID(), "fake", "fake_123", Money.ofCents(5400));
    }
}
