package com.poltrona.reservation.adapter.out.persistence;

import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaReservationRepository implements ReservationRepository {

    private final ReservationJpaRepository reservations;

    public JpaReservationRepository(ReservationJpaRepository reservations) {
        this.reservations = reservations;
    }

    @Override
    public void save(Reservation reservation) {
        ReservationEntity entity = reservations.findById(reservation.id())
                .orElseGet(() -> ReservationEntity.from(reservation));
        entity.updateStatus(reservation.status());
        reservations.save(entity);
    }

    @Override
    public Optional<Reservation> findById(UUID id) {
        return reservations.findById(id).map(ReservationEntity::toDomain);
    }

    @Override
    public boolean hasPending(UUID buyerId, UUID showtimeId) {
        return reservations.existsByBuyerIdAndShowtimeIdAndStatus(buyerId, showtimeId, ReservationStatus.PENDING);
    }
}
