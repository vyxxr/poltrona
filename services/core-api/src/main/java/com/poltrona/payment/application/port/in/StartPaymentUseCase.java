package com.poltrona.payment.application.port.in;

import com.poltrona.payment.application.port.out.PaymentSession;

public interface StartPaymentUseCase {

    PaymentSession start(StartPaymentCommand command);
}
