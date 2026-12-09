package com.poltrona.catalog.domain.model;

import java.util.List;

public record Room(String name, int gridRows, int gridColumns, List<Seat> seats) {

    public Room {
        seats = List.copyOf(seats);
    }
}
