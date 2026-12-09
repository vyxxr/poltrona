package com.poltrona.reservation.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.poltrona.shared.domain.Money;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ReservationItemTest {

    private final Money fullPrice = Money.ofCents(3601);

    @Test
    void fullPriceTicketCostsTheShowtimePrice() {
        ReservationItem item = ReservationItem.of(UUID.randomUUID(), TicketType.FULL, fullPrice);

        assertThat(item.price()).isEqualTo(Money.ofCents(3601));
    }

    @Test
    void halfPriceTicketCostsHalfRoundedDown() {
        ReservationItem item = ReservationItem.of(UUID.randomUUID(), TicketType.HALF, fullPrice);

        assertThat(item.price()).isEqualTo(Money.ofCents(1800));
    }
}
