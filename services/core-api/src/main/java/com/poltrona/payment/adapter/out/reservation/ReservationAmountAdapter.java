package com.poltrona.payment.adapter.out.reservation;

import com.poltrona.payment.application.port.out.ReservationAmountPort;
import com.poltrona.reservation.application.port.in.GetAmountToPayUseCase;
import com.poltrona.shared.domain.Money;
import java.util.UUID;

public class ReservationAmountAdapter implements ReservationAmountPort {

    private final GetAmountToPayUseCase getAmountToPay;

    public ReservationAmountAdapter(GetAmountToPayUseCase getAmountToPay) {
        this.getAmountToPay = getAmountToPay;
    }

    @Override
    public Money amountToPay(UUID buyerId, UUID reservationId) {
        return getAmountToPay.amountToPay(buyerId, reservationId);
    }
}
