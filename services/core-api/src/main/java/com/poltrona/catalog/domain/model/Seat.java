package com.poltrona.catalog.domain.model;

public record Seat(String row, int number, int gridRow, int gridColumn, SeatType type) {

    public String label() {
        return row + number;
    }
}
