package com.poltrona.catalog.adapter.out.persistence;

import com.poltrona.catalog.domain.model.ShowtimeSeat;
import com.poltrona.catalog.domain.model.ShowtimeSeatStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "showtime_seat")
class ShowtimeSeatEntity {

    @Id
    private UUID id;

    @Column(name = "seat_id", nullable = false)
    private UUID seatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShowtimeSeatStatus status;

    @Column(name = "reservation_id")
    private UUID reservationId;

    protected ShowtimeSeatEntity() {
    }

    static ShowtimeSeatEntity from(ShowtimeSeat seat) {
        ShowtimeSeatEntity entity = new ShowtimeSeatEntity();
        entity.id = seat.id();
        entity.seatId = seat.seatId();
        entity.status = seat.status();
        entity.reservationId = seat.reservationId().orElse(null);
        return entity;
    }

    ShowtimeSeat toDomain() {
        return ShowtimeSeat.restore(id, seatId, status, reservationId);
    }
}
