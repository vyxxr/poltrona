package com.poltrona.catalog.domain.model;

import java.util.UUID;

public record Seat(UUID id, String row, int number, int gridRow, int gridColumn, SeatType type) {

    public String label() {
        return row + number;
    }
}
