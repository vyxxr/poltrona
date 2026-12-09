package com.poltrona.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.poltrona.catalog.domain.exception.InvalidRoomLayoutException;
import org.junit.jupiter.api.Test;

class RoomLayoutParserTest {

    private final RoomLayoutParser parser = new RoomLayoutParser();

    @Test
    void placesEachSeatOnTheGrid() {
        Room room = parser.parse("Sala 1", "A  SS_S");

        assertThat(room.seats())
                .extracting(Seat::label, Seat::gridRow, Seat::gridColumn, Seat::type)
                .containsExactly(
                        tuple("A1", 1, 1, SeatType.STANDARD),
                        tuple("A2", 1, 2, SeatType.STANDARD),
                        tuple("A3", 1, 4, SeatType.STANDARD));
    }

    @Test
    void numbersSeatsFromLeftToRightInEachRow() {
        Room room = parser.parse("Sala 1", """
                A  S_S
                B  _SS
                """);

        assertThat(room.seats()).extracting(Seat::label).containsExactly("A1", "A2", "B1", "B2");
        assertThat(room.seats()).extracting(Seat::gridRow).containsExactly(1, 1, 2, 2);
    }

    @Test
    void readsSeatTypes() {
        Room room = parser.parse("Sala 1", "J  WC_S");

        assertThat(room.seats()).extracting(Seat::type).containsExactly(
                SeatType.WHEELCHAIR, SeatType.COMPANION, SeatType.STANDARD);
    }

    @Test
    void sizesTheGridFromTheLayout() {
        Room room = parser.parse("Sala 1", """
                A  SSSS_SS
                B  SSSS_SS
                C  SSSS_SS
                """);

        assertThat(room.gridRows()).isEqualTo(3);
        assertThat(room.gridColumns()).isEqualTo(7);
    }

    @Test
    void ignoresCommentsAndBlankLines() {
        Room room = parser.parse("Sala 1", """
                # Room 1 — screen at the top

                A  SS
                """);

        assertThat(room.gridRows()).isEqualTo(1);
        assertThat(room.seats()).hasSize(2);
    }

    @Test
    void rejectsUnknownCells() {
        assertThatThrownBy(() -> parser.parse("Sala 1", "A  SX"))
                .isInstanceOf(InvalidRoomLayoutException.class)
                .hasMessageContaining("X");
    }

    @Test
    void rejectsRowsOfDifferentWidths() {
        assertThatThrownBy(() -> parser.parse("Sala 1", """
                A  SSS
                B  SS
                """))
                .isInstanceOf(InvalidRoomLayoutException.class)
                .hasMessageContaining("B");
    }

    @Test
    void rejectsRepeatedRowLabels() {
        assertThatThrownBy(() -> parser.parse("Sala 1", """
                A  SS
                A  SS
                """))
                .isInstanceOf(InvalidRoomLayoutException.class)
                .hasMessageContaining("A");
    }

    @Test
    void rejectsLayoutWithoutSeats() {
        assertThatThrownBy(() -> parser.parse("Sala 1", "A  ___"))
                .isInstanceOf(InvalidRoomLayoutException.class);
    }
}
