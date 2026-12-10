package com.poltrona.payment.adapter.out.reservation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReservationConfirmationAdapterTest {

    @Test
    void asksTheReservationModuleToConfirm() {
        UUID reservationId = UUID.randomUUID();
        ReservationConfirmationAdapter adapter = new ReservationConfirmationAdapter(reservationId::equals);

        assertThat(adapter.confirm(reservationId)).isTrue();
        assertThat(adapter.confirm(UUID.randomUUID())).isFalse();
    }
}
