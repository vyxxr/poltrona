package com.poltrona.reservation.adapter.out.persistence;

import com.poltrona.reservation.domain.model.ReservationStatus;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface ReservationJpaRepository extends JpaRepository<ReservationEntity, UUID> {

    boolean existsByBuyerIdAndShowtimeIdAndStatus(UUID buyerId, UUID showtimeId, ReservationStatus status);
}
