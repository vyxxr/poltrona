package com.poltrona.catalog.domain.exception;

import java.util.UUID;

public class SalesClosedException extends RuntimeException {

    public SalesClosedException(UUID showtimeId) {
        super("Sales for showtime " + showtimeId + " are closed");
    }
}
