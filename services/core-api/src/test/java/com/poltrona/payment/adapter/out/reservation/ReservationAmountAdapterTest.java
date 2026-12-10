package com.poltrona.payment.adapter.out.reservation;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.shared.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReservationAmountAdapterTest {

    @Test
    void asksTheReservationModuleForTheAmountToPay() {
        UUID buyerId = UUID.randomUUID();
        UUID reservationId = UUID.randomUUID();
        ReservationAmountAdapter adapter = new ReservationAmountAdapter((buyer, reservation) ->
                buyer.equals(buyerId) && reservation.equals(reservationId) ? Money.ofCents(5400) : Money.ofCents(0));

        assertThat(adapter.amountToPay(buyerId, reservationId)).isEqualTo(Money.ofCents(5400));
    }
}
