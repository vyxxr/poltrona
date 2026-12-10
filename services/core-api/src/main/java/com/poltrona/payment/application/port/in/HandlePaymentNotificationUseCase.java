package com.poltrona.payment.application.port.in;

public interface HandlePaymentNotificationUseCase {

    void handle(PaymentNotification notification);
}
