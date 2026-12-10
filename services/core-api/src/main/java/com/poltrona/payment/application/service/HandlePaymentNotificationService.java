package com.poltrona.payment.application.service;

import com.poltrona.payment.application.port.in.HandlePaymentNotificationUseCase;
import com.poltrona.payment.application.port.in.PaymentNotification;
import com.poltrona.payment.application.port.out.PaymentGateway;
import com.poltrona.payment.application.port.out.PaymentRepository;
import com.poltrona.payment.application.port.out.ReservationConfirmationPort;
import com.poltrona.payment.domain.exception.PaymentNotFoundException;
import com.poltrona.payment.domain.model.Payment;
import com.poltrona.payment.domain.model.PaymentStatus;

/** FR09.1. Repeated notifications change nothing: each step only runs from the state that expects it. */
public class HandlePaymentNotificationService implements HandlePaymentNotificationUseCase {

    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final ReservationConfirmationPort reservations;

    public HandlePaymentNotificationService(PaymentRepository payments, PaymentGateway gateway,
                                            ReservationConfirmationPort reservations) {
        this.payments = payments;
        this.gateway = gateway;
        this.reservations = reservations;
    }

    @Override
    public void handle(PaymentNotification notification) {
        Payment payment = payments.findByExternalReference(notification.externalReference())
                .orElseThrow(() -> new PaymentNotFoundException(notification.externalReference()));
        switch (notification.status()) {
            case AUTHORIZED -> handleAuthorization(payment);
            case DECLINED -> handleDecline(payment);
            case CANCELLED -> handleCancellation(payment);
            case CREATED, CAPTURED -> {
                // CAPTURED only confirms the capture this service already made.
            }
        }
        payments.save(payment);
    }

    /**
     * BR11. Runs in one transaction with the confirmation: if the capture fails, the confirmation is
     * rolled back and the provider's retry finds the reservation still pending (docs/06-flows.md).
     */
    private void handleAuthorization(Payment payment) {
        if (payment.status() == PaymentStatus.CAPTURED || payment.status() == PaymentStatus.CANCELLED) {
            return;
        }
        if (payment.status() == PaymentStatus.DECLINED) {
            payment.retry();
        }
        payment.authorize();
        if (reservations.confirm(payment.reservationId())) {
            gateway.capture(payment.externalReference(), "capture-" + payment.reservationId());
            payment.capture();
        } else {
            gateway.cancel(payment.externalReference());
            payment.cancel();
        }
    }

    private void handleDecline(Payment payment) {
        if (payment.status() == PaymentStatus.CREATED) {
            payment.decline();
        }
    }

    private void handleCancellation(Payment payment) {
        if (payment.status() != PaymentStatus.CANCELLED && payment.status() != PaymentStatus.CAPTURED) {
            payment.cancel();
        }
    }
}
