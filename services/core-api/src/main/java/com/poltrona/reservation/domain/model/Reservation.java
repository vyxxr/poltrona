package com.poltrona.reservation.domain.model;

import com.poltrona.reservation.domain.exception.InvalidReservationException;
import com.poltrona.reservation.domain.exception.ReservationStatusException;
import com.poltrona.shared.domain.Money;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class Reservation {

    private static final Duration HOLD_TIME = Duration.ofMinutes(10);
    private static final int MAX_SEATS = 8;

    private final UUID id;
    private final UUID buyerId;
    private final UUID showtimeId;
    private final List<ReservationItem> items;
    private final Instant createdAt;
    private final Instant expiresAt;
    private ReservationStatus status;

    private Reservation(UUID id, UUID buyerId, UUID showtimeId, List<ReservationItem> items,
                        Instant createdAt, Instant expiresAt, ReservationStatus status) {
        this.id = id;
        this.buyerId = buyerId;
        this.showtimeId = showtimeId;
        this.items = List.copyOf(items);
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.status = status;
    }

    /** BR02, BR04: 1 to 8 different seats, held for 10 minutes. */
    public static Reservation hold(UUID buyerId, UUID showtimeId, List<ReservationItem> items, Instant now) {
        if (items.isEmpty() || items.size() > MAX_SEATS) {
            throw new InvalidReservationException("A reservation has 1 to " + MAX_SEATS + " seats, got " + items.size());
        }
        long distinctSeats = items.stream().map(ReservationItem::showtimeSeatId).distinct().count();
        if (distinctSeats != items.size()) {
            throw new InvalidReservationException("The same seat cannot be reserved twice");
        }
        return new Reservation(UUID.randomUUID(), buyerId, showtimeId, items,
                now, now.plus(HOLD_TIME), ReservationStatus.PENDING);
    }

    /** Rebuilds a reservation as it was saved. */
    public static Reservation restore(UUID id, UUID buyerId, UUID showtimeId, List<ReservationItem> items,
                                      Instant createdAt, Instant expiresAt, ReservationStatus status) {
        return new Reservation(id, buyerId, showtimeId, items, createdAt, expiresAt, status);
    }

    /** BR06: past the deadline the reservation is no longer active, even before it is marked as expired. */
    public boolean isActiveAt(Instant now) {
        return status == ReservationStatus.PENDING && now.isBefore(expiresAt);
    }

    /** BR04: still pending at or after the deadline, so it is due to be expired. */
    public boolean isOverdueAt(Instant now) {
        return status == ReservationStatus.PENDING && !now.isBefore(expiresAt);
    }

    /** BR05: only an active reservation can be cancelled. */
    public void cancel(Instant now) {
        if (!isActiveAt(now)) {
            throw new ReservationStatusException("Reservation " + id + " can no longer be cancelled");
        }
        status = ReservationStatus.CANCELLED;
    }

    /** BR05, BR06, BR12: only an active reservation can start a payment, always for its total. */
    public Money amountToPayAt(Instant now) {
        if (!isActiveAt(now)) {
            throw new ReservationStatusException("Reservation " + id + " can no longer be paid");
        }
        return totalAmount();
    }

    /** BR11: a captured payment confirms a pending reservation, even if it arrives after the deadline. */
    public void confirm() {
        requirePending();
        status = ReservationStatus.CONFIRMED;
    }

    public void expire(Instant now) {
        requirePending();
        if (now.isBefore(expiresAt)) {
            throw new ReservationStatusException("Reservation " + id + " is still within its deadline");
        }
        status = ReservationStatus.EXPIRED;
    }

    /** BR07: confirmed, expired and cancelled are final. */
    private void requirePending() {
        if (status != ReservationStatus.PENDING) {
            throw new ReservationStatusException("Reservation " + id + " is already " + status);
        }
    }

    /** BR08 */
    public Money totalAmount() {
        return items.stream().map(ReservationItem::price).reduce(Money.ofCents(0), Money::plus);
    }

    public UUID id() {
        return id;
    }

    public UUID buyerId() {
        return buyerId;
    }

    public UUID showtimeId() {
        return showtimeId;
    }

    public List<ReservationItem> items() {
        return items;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public ReservationStatus status() {
        return status;
    }
}
