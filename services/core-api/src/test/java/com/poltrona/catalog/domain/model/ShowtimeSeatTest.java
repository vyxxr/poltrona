package com.poltrona.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.poltrona.catalog.domain.exception.SeatUnavailableException;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShowtimeSeatTest {

    private final UUID reservationId = UUID.randomUUID();
    private final UUID otherReservationId = UUID.randomUUID();
    private final ShowtimeSeat seat = ShowtimeSeat.available(UUID.randomUUID());

    @Test
    void startsAvailable() {
        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
        assertThat(seat.reservationId()).isEmpty();
    }

    @Test
    void holdingMarksTheSeatAsHeldByTheReservation() {
        seat.hold(reservationId);

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.HELD);
        assertThat(seat.reservationId()).contains(reservationId);
    }

    @Test
    void cannotHoldASeatThatIsAlreadyHeld() {
        seat.hold(reservationId);

        assertThatThrownBy(() -> seat.hold(otherReservationId))
                .isInstanceOf(SeatUnavailableException.class);
    }

    @Test
    void cannotHoldASoldSeat() {
        seat.hold(reservationId);
        seat.sell(reservationId);

        assertThatThrownBy(() -> seat.hold(otherReservationId))
                .isInstanceOf(SeatUnavailableException.class);
    }

    @Test
    void releasingMakesTheSeatAvailableAgain() {
        seat.hold(reservationId);

        seat.release(reservationId);

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.AVAILABLE);
        assertThat(seat.reservationId()).isEmpty();
    }

    @Test
    void anotherReservationCannotReleaseTheSeat() {
        seat.hold(reservationId);

        assertThatThrownBy(() -> seat.release(otherReservationId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.HELD);
    }

    @Test
    void sellingMarksTheSeatAsSold() {
        seat.hold(reservationId);

        seat.sell(reservationId);

        assertThat(seat.status()).isEqualTo(ShowtimeSeatStatus.SOLD);
    }

    @Test
    void anotherReservationCannotBuyTheSeat() {
        seat.hold(reservationId);

        assertThatThrownBy(() -> seat.sell(otherReservationId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotSellASeatThatWasNotHeld() {
        assertThatThrownBy(() -> seat.sell(reservationId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotReleaseASoldSeat() {
        seat.hold(reservationId);
        seat.sell(reservationId);

        assertThatThrownBy(() -> seat.release(reservationId))
                .isInstanceOf(IllegalStateException.class);
    }
}
