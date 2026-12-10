package com.poltrona.payment.application.service;

import com.poltrona.payment.application.port.in.StartPaymentCommand;
import com.poltrona.payment.application.port.in.StartPaymentUseCase;
import com.poltrona.payment.application.port.out.PaymentGateway;
import com.poltrona.payment.application.port.out.PaymentRepository;
import com.poltrona.payment.application.port.out.PaymentRequest;
import com.poltrona.payment.application.port.out.PaymentSession;
import com.poltrona.payment.application.port.out.ReservationAmountPort;
import com.poltrona.payment.domain.model.Payment;
import com.poltrona.shared.domain.Money;

public class StartPaymentService implements StartPaymentUseCase {

    private final ReservationAmountPort reservations;
    private final PaymentRepository payments;
    private final PaymentGateway gateway;

    public StartPaymentService(ReservationAmountPort reservations, PaymentRepository payments, PaymentGateway gateway) {
        this.reservations = reservations;
        this.payments = payments;
        this.gateway = gateway;
    }

    /**
     * The reservation id is the idempotency key, so a reservation has a single payment at the gateway:
     * starting again (another tab, or another card after a decline, BR13) returns the same session.
     */
    @Override
    public PaymentSession start(StartPaymentCommand command) {
        Money amount = reservations.amountToPay(command.buyerId(), command.reservationId());
        String idempotencyKey = command.reservationId().toString();
        PaymentSession session = gateway.start(new PaymentRequest(command.reservationId(), amount, idempotencyKey));
        if (payments.findByReservationId(command.reservationId()).isEmpty()) {
            payments.save(Payment.create(command.reservationId(), session.provider(), session.externalReference(),
                    amount));
        }
        return session;
    }
}
