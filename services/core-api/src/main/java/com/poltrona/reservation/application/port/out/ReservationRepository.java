package com.poltrona.reservation.application.port.out;

import com.poltrona.reservation.domain.model.Reservation;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository {

    void save(Reservation reservation);

    Optional<Reservation> findById(UUID id);

    boolean hasPending(UUID buyerId, UUID showtimeId);
}
