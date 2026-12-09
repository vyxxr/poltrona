package com.poltrona.catalog.domain.exception;

import java.util.UUID;

public class SeatNotInShowtimeException extends RuntimeException {

    public SeatNotInShowtimeException(UUID showtimeId, UUID showtimeSeatId) {
        super("Seat " + showtimeSeatId + " is not in showtime " + showtimeId);
    }
}
