package com.poltrona.reservation.adapter.out.persistence;

import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "reservation")
class ReservationEntity {

    @Id
    private UUID id;

    @Column(name = "buyer_id", nullable = false)
    private UUID buyerId;

    @Column(name = "showtime_id", nullable = false)
    private UUID showtimeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reservation_item", joinColumns = @JoinColumn(name = "reservation_id"))
    private List<ReservationItemEmbeddable> items = new ArrayList<>();

    protected ReservationEntity() {
    }

    static ReservationEntity from(Reservation reservation) {
        ReservationEntity entity = new ReservationEntity();
        entity.id = reservation.id();
        entity.buyerId = reservation.buyerId();
        entity.showtimeId = reservation.showtimeId();
        entity.status = reservation.status();
        entity.createdAt = reservation.createdAt();
        entity.expiresAt = reservation.expiresAt();
        entity.items = new ArrayList<>(reservation.items().stream().map(ReservationItemEmbeddable::from).toList());
        return entity;
    }

    /** Only the status changes after a reservation is created; everything else is final in the domain. */
    void updateStatus(ReservationStatus status) {
        this.status = status;
    }

    Reservation toDomain() {
        return Reservation.restore(id, buyerId, showtimeId,
                items.stream().map(ReservationItemEmbeddable::toDomain).toList(), createdAt, expiresAt, status);
    }
}
