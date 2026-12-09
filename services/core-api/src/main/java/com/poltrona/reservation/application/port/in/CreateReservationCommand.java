package com.poltrona.reservation.application.port.in;

import com.poltrona.reservation.domain.model.TicketType;
import java.util.List;
import java.util.UUID;

public record CreateReservationCommand(UUID buyerId, UUID showtimeId, List<RequestedSeat> seats) {

    public CreateReservationCommand {
        seats = List.copyOf(seats);
    }

    public record RequestedSeat(UUID showtimeSeatId, TicketType ticketType) {
    }
}
