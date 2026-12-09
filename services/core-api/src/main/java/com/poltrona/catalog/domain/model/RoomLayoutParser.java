package com.poltrona.catalog.domain.model;

import com.poltrona.catalog.domain.exception.InvalidRoomLayoutException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Reads a room layout written as text (ADR 0017), one line per row:
 * {@code A  SSSS_SSSS}, where S = standard, W = wheelchair, C = companion, _ = aisle.
 */
public class RoomLayoutParser {

    private static final char AISLE = '_';

    public Room parse(String name, String layout) {
        List<String> lines = layout.lines()
                .map(String::strip)
                .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .toList();

        List<Seat> seats = new ArrayList<>();
        Set<String> rowLabels = new HashSet<>();
        int gridColumns = 0;

        for (int i = 0; i < lines.size(); i++) {
            String[] parts = lines.get(i).split("\\s+");
            if (parts.length != 2) {
                throw new InvalidRoomLayoutException("Expected '<row> <cells>', got: " + lines.get(i));
            }
            String row = parts[0];
            String cells = parts[1];

            if (!rowLabels.add(row)) {
                throw new InvalidRoomLayoutException("Row " + row + " appears more than once");
            }
            if (i == 0) {
                gridColumns = cells.length();
            } else if (cells.length() != gridColumns) {
                throw new InvalidRoomLayoutException("Row " + row + " has " + cells.length()
                        + " cells, expected " + gridColumns);
            }

            seats.addAll(parseRow(row, i + 1, cells));
        }

        if (seats.isEmpty()) {
            throw new InvalidRoomLayoutException("Layout has no seats");
        }
        return new Room(UUID.randomUUID(), name, lines.size(), gridColumns, seats);
    }

    private List<Seat> parseRow(String row, int gridRow, String cells) {
        List<Seat> seats = new ArrayList<>();
        for (int column = 0; column < cells.length(); column++) {
            char cell = cells.charAt(column);
            if (cell != AISLE) {
                seats.add(new Seat(UUID.randomUUID(), row, seats.size() + 1, gridRow, column + 1, seatType(cell)));
            }
        }
        return seats;
    }

    private SeatType seatType(char cell) {
        return switch (cell) {
            case 'S' -> SeatType.STANDARD;
            case 'W' -> SeatType.WHEELCHAIR;
            case 'C' -> SeatType.COMPANION;
            default -> throw new InvalidRoomLayoutException("Unknown cell '" + cell + "'");
        };
    }
}
