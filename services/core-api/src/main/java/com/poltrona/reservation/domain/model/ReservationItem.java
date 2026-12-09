package com.poltrona.reservation.domain.model;

import com.poltrona.shared.domain.Money;
import java.util.UUID;

public record ReservationItem(UUID showtimeSeatId, TicketType ticketType, Money price) {

    /** BR08, BR14: the price is fixed when the seat is reserved. */
    public static ReservationItem of(UUID showtimeSeatId, TicketType ticketType, Money fullPrice) {
        Money price = ticketType == TicketType.HALF ? fullPrice.half() : fullPrice;
        return new ReservationItem(showtimeSeatId, ticketType, price);
    }
}
