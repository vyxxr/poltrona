package com.poltrona.payment.adapter.out.gateway.fake;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.payment.application.port.out.PaymentRequest;
import com.poltrona.payment.application.port.out.PaymentSession;
import com.poltrona.payment.domain.model.PaymentStatus;
import com.poltrona.shared.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FakePaymentGatewayTest {

    private final FakePaymentGateway gateway = new FakePaymentGateway();

    @Test
    void startsACreatedPayment() {
        PaymentSession session = start("key-1");

        assertThat(session.provider()).isEqualTo("fake");
        assertThat(gateway.fetchStatus(session.externalReference())).isEqualTo(PaymentStatus.CREATED);
    }

    @Test
    void sameIdempotencyKeyReturnsTheSamePayment() {
        PaymentSession first = start("key-1");
        PaymentSession second = start("key-1");

        assertThat(second).isEqualTo(first);
    }

    @Test
    void capturesAnAuthorizedPayment() {
        String reference = start("key-1").externalReference();
        gateway.authorize(reference);

        gateway.capture(reference, "key-1");

        assertThat(gateway.fetchStatus(reference)).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void capturingTwiceDoesNothingTheSecondTime() {
        String reference = start("key-1").externalReference();
        gateway.authorize(reference);
        gateway.capture(reference, "key-1");

        gateway.capture(reference, "key-1");

        assertThat(gateway.fetchStatus(reference)).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void cannotCaptureBeforeAuthorization() {
        String reference = start("key-1").externalReference();

        assertThatThrownBy(() -> gateway.capture(reference, "key-1")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void refusesAuthorizationAfterCancellation() {
        String reference = start("key-1").externalReference();
        gateway.cancel(reference);

        assertThatThrownBy(() -> gateway.authorize(reference)).isInstanceOf(IllegalStateException.class);
        assertThat(gateway.fetchStatus(reference)).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void cannotCancelACapturedPayment() {
        String reference = start("key-1").externalReference();
        gateway.authorize(reference);
        gateway.capture(reference, "key-1");

        assertThatThrownBy(() -> gateway.cancel(reference)).isInstanceOf(IllegalStateException.class);
    }

    private PaymentSession start(String idempotencyKey) {
        return gateway.start(new PaymentRequest(UUID.randomUUID(), Money.ofCents(5400), idempotencyKey));
    }
}
