package com.poltrona.catalog.domain.exception;

import java.util.UUID;

public class SeatUnavailableException extends RuntimeException {

    public SeatUnavailableException(UUID showtimeSeatId) {
        super("Seat " + showtimeSeatId + " is not available");
    }
}
