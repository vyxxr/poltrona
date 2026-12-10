package com.poltrona.payment.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.payment.adapter.out.gateway.fake.FakePaymentGateway;
import com.poltrona.payment.application.port.in.PaymentNotification;
import com.poltrona.payment.application.port.out.PaymentRequest;
import com.poltrona.payment.application.port.out.PaymentSession;
import com.poltrona.payment.application.port.out.ReservationConfirmationPort;
import com.poltrona.payment.domain.exception.PaymentNotFoundException;
import com.poltrona.payment.domain.model.Payment;
import com.poltrona.payment.domain.model.PaymentStatus;
import com.poltrona.shared.domain.Money;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HandlePaymentNotificationServiceTest {

    private final InMemoryPaymentRepository payments = new InMemoryPaymentRepository();
    private final FakePaymentGateway gateway = new FakePaymentGateway();
    private final List<UUID> confirmedReservations = new ArrayList<>();

    private final Payment payment = startPayment();

    @Test
    void capturesTheAuthorizationAndConfirmsAPendingReservation() {
        gateway.authorize(payment.externalReference());

        handle(PaymentStatus.AUTHORIZED, reservationStillPending());

        assertThat(confirmedReservations).containsExactly(payment.reservationId());
        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(gateway.fetchStatus(payment.externalReference())).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void cancelsTheAuthorizationWhenTheReservationCanNoLongerBeConfirmed() {
        gateway.authorize(payment.externalReference());

        handle(PaymentStatus.AUTHORIZED, reservationAlreadyExpired());

        assertThat(payment.status()).isEqualTo(PaymentStatus.CANCELLED);
        assertThat(gateway.fetchStatus(payment.externalReference())).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void ignoresARepeatedAuthorization() {
        gateway.authorize(payment.externalReference());
        handle(PaymentStatus.AUTHORIZED, reservationStillPending());

        handle(PaymentStatus.AUTHORIZED, reservationStillPending());

        assertThat(confirmedReservations).hasSize(1);
        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void recordsADeclinedCard() {
        handle(PaymentStatus.DECLINED, reservationStillPending());

        assertThat(payment.status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(confirmedReservations).isEmpty();
    }

    @Test
    void anotherCardCanBeAuthorizedAfterADecline() {
        handle(PaymentStatus.DECLINED, reservationStillPending());
        gateway.authorize(payment.externalReference());

        handle(PaymentStatus.AUTHORIZED, reservationStillPending());

        assertThat(payment.status()).isEqualTo(PaymentStatus.CAPTURED);
    }

    @Test
    void recordsACancellationMadeAtTheProvider() {
        handle(PaymentStatus.CANCELLED, reservationStillPending());

        assertThat(payment.status()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void rejectsANotificationForAnUnknownPayment() {
        PaymentNotification notification = new PaymentNotification("fake", "evt_1", "fake_unknown",
                PaymentStatus.AUTHORIZED);
        HandlePaymentNotificationService service = new HandlePaymentNotificationService(payments, gateway,
                reservationStillPending());

        assertThatThrownBy(() -> service.handle(notification)).isInstanceOf(PaymentNotFoundException.class);
    }

    private void handle(PaymentStatus status, ReservationConfirmationPort reservations) {
        PaymentNotification notification = new PaymentNotification("fake", "evt_" + UUID.randomUUID(),
                payment.externalReference(), status);
        new HandlePaymentNotificationService(payments, gateway, reservations).handle(notification);
    }

    private ReservationConfirmationPort reservationStillPending() {
        return reservationId -> {
            confirmedReservations.add(reservationId);
            return true;
        };
    }

    private ReservationConfirmationPort reservationAlreadyExpired() {
        return reservationId -> false;
    }

    private Payment startPayment() {
        UUID reservationId = UUID.randomUUID();
        Money amount = Money.ofCents(5400);
        PaymentSession session = gateway.start(new PaymentRequest(reservationId, amount, reservationId.toString()));
        Payment created = Payment.create(reservationId, session.provider(), session.externalReference(), amount);
        payments.save(created);
        return created;
    }
}
