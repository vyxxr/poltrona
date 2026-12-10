package com.poltrona.catalog.domain.exception;

import java.util.UUID;

public class ShowtimeNotFoundException extends RuntimeException {

    public ShowtimeNotFoundException(UUID showtimeId) {
        super("Showtime " + showtimeId + " not found");
    }
}
