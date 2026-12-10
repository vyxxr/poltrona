package com.poltrona.reservation.application.port.in;

import com.poltrona.shared.domain.Money;
import java.util.UUID;

public interface GetAmountToPayUseCase {

    Money amountToPay(UUID buyerId, UUID reservationId);
}
