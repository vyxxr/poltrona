package com.poltrona.catalog.domain.model;

import java.util.List;
import java.util.UUID;

public record Room(UUID id, String name, int gridRows, int gridColumns, List<Seat> seats) {

    public Room {
        seats = List.copyOf(seats);
    }
}
