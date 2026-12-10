package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.out.ReservationRepository;
import com.poltrona.reservation.domain.model.Reservation;
import com.poltrona.reservation.domain.model.ReservationStatus;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

class InMemoryReservationRepository implements ReservationRepository {

    private final Map<UUID, Reservation> reservations = new HashMap<>();

    @Override
    public void save(Reservation reservation) {
        reservations.put(reservation.id(), reservation);
    }

    @Override
    public boolean hasPending(UUID buyerId, UUID showtimeId) {
        return reservations.values().stream()
                .anyMatch(reservation -> reservation.buyerId().equals(buyerId)
                        && reservation.showtimeId().equals(showtimeId)
                        && reservation.status() == ReservationStatus.PENDING);
    }

    @Override
    public Optional<Reservation> findById(UUID id) {
        return Optional.ofNullable(reservations.get(id));
    }
}
