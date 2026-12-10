package com.poltrona.payment.application.port.out;

import com.poltrona.shared.domain.Money;
import java.util.UUID;

/** BR12: the amount to charge comes from the reservation module, never from the client. */
public interface ReservationAmountPort {

    /** Fails if the reservation is not the buyer's or can no longer be paid (BR05, BR06). */
    Money amountToPay(UUID buyerId, UUID reservationId);
}
