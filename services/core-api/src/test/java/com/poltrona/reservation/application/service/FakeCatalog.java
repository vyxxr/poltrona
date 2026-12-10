package com.poltrona.reservation.application.service;

import com.poltrona.reservation.application.port.out.SeatHoldPort;
import com.poltrona.reservation.application.port.out.SeatReleasePort;
import com.poltrona.reservation.application.port.out.ShowtimePricePort;
import com.poltrona.shared.domain.Money;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Stands in for the catalog module: every showtime has the same price and every seat can be held. */
class FakeCatalog implements ShowtimePricePort, SeatHoldPort, SeatReleasePort {

    private final Money fullPrice;
    private final Map<UUID, UUID> reservationBySeat = new HashMap<>();

    FakeCatalog(Money fullPrice) {
        this.fullPrice = fullPrice;
    }

    @Override
    public Money fullPriceOf(UUID showtimeId) {
        return fullPrice;
    }

    @Override
    public void hold(UUID showtimeId, List<UUID> showtimeSeatIds, UUID reservationId) {
        showtimeSeatIds.forEach(seatId -> reservationBySeat.put(seatId, reservationId));
    }

    @Override
    public void release(UUID showtimeId, UUID reservationId) {
        reservationBySeat.values().removeIf(reservationId::equals);
    }

    Optional<UUID> holderOf(UUID showtimeSeatId) {
        return Optional.ofNullable(reservationBySeat.get(showtimeSeatId));
    }
}
