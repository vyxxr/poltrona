package com.poltrona.reservation.adapter.out.persistence;

import com.poltrona.reservation.domain.model.ReservationItem;
import com.poltrona.reservation.domain.model.TicketType;
import com.poltrona.shared.domain.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.util.UUID;

@Embeddable
class ReservationItemEmbeddable {

    @Column(name = "showtime_seat_id", nullable = false)
    private UUID showtimeSeatId;

    @Enumerated(EnumType.STRING)
    @Column(name = "ticket_type", nullable = false)
    private TicketType ticketType;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    protected ReservationItemEmbeddable() {
    }

    static ReservationItemEmbeddable from(ReservationItem item) {
        ReservationItemEmbeddable embeddable = new ReservationItemEmbeddable();
        embeddable.showtimeSeatId = item.showtimeSeatId();
        embeddable.ticketType = item.ticketType();
        embeddable.priceCents = item.price().cents();
        return embeddable;
    }

    ReservationItem toDomain() {
        return new ReservationItem(showtimeSeatId, ticketType, Money.ofCents(priceCents));
    }
}
