package com.poltrona.catalog.domain.model;

import com.poltrona.catalog.domain.exception.SalesClosedException;
import com.poltrona.catalog.domain.exception.SeatNotInShowtimeException;
import com.poltrona.catalog.domain.exception.SeatUnavailableException;
import com.poltrona.shared.domain.Money;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class Showtime {

    /** BR20: trailers and cleaning between showtimes. */
    private static final Duration BREAK_AFTER_MOVIE = Duration.ofMinutes(20);

    private final UUID id;
    private final UUID movieId;
    private final UUID roomId;
    private final Instant startsAt;
    private final Instant endsAt;
    private final ShowtimeFormat format;
    private final AudioType audio;
    private final Money price;
    private final List<ShowtimeSeat> seats;

    private Showtime(UUID id, UUID movieId, UUID roomId, Instant startsAt, Instant endsAt,
                     ShowtimeFormat format, AudioType audio, Money price, List<ShowtimeSeat> seats) {
        this.id = id;
        this.movieId = movieId;
        this.roomId = roomId;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.format = format;
        this.audio = audio;
        this.price = price;
        this.seats = List.copyOf(seats);
    }

    /** BR21: every seat in the room starts available. */
    public static Showtime schedule(UUID movieId, Duration movieRuntime, Room room, Instant startsAt,
                                    ShowtimeFormat format, AudioType audio, Money price) {
        if (price.isZero()) {
            throw new IllegalArgumentException("A showtime must have a price");
        }
        Instant endsAt = startsAt.plus(movieRuntime).plus(BREAK_AFTER_MOVIE);
        List<ShowtimeSeat> seats = room.seats().stream()
                .map(seat -> ShowtimeSeat.available(seat.id()))
                .toList();
        return new Showtime(UUID.randomUUID(), movieId, room.id(), startsAt, endsAt, format, audio, price, seats);
    }

    /** Rebuilds a showtime already scheduled, as it was saved. */
    public static Showtime restore(UUID id, UUID movieId, UUID roomId, Instant startsAt, Instant endsAt,
                                   ShowtimeFormat format, AudioType audio, Money price, List<ShowtimeSeat> seats) {
        return new Showtime(id, movieId, roomId, startsAt, endsAt, format, audio, price, seats);
    }

    /** BR09, BR02, BR01: holds every requested seat, or none if any of them cannot be held. */
    public void hold(List<UUID> showtimeSeatIds, UUID reservationId, Instant now) {
        if (!isOpenForSalesAt(now)) {
            throw new SalesClosedException(id);
        }
        List<ShowtimeSeat> requestedSeats = showtimeSeatIds.stream().map(this::seat).toList();
        requireAllAvailable(requestedSeats);
        requestedSeats.forEach(seat -> seat.hold(reservationId));
    }

    /** Releases the seats still held by the reservation; does nothing if it holds none (repeated cancellation or expiration). */
    public void releaseSeatsOf(UUID reservationId) {
        seats.stream()
                .filter(seat -> seat.isHeldBy(reservationId))
                .forEach(seat -> seat.release(reservationId));
    }

    /** BR11: marks the seats held by a confirmed reservation as sold; does nothing if it holds none (repeated confirmation). */
    public void sellSeatsOf(UUID reservationId) {
        seats.stream()
                .filter(seat -> seat.isHeldBy(reservationId))
                .forEach(seat -> seat.sell(reservationId));
    }

    private ShowtimeSeat seat(UUID showtimeSeatId) {
        return seats.stream()
                .filter(seat -> seat.id().equals(showtimeSeatId))
                .findFirst()
                .orElseThrow(() -> new SeatNotInShowtimeException(id, showtimeSeatId));
    }

    private static void requireAllAvailable(List<ShowtimeSeat> seats) {
        for (ShowtimeSeat seat : seats) {
            if (seat.status() != ShowtimeSeatStatus.AVAILABLE) {
                throw new SeatUnavailableException(seat.id());
            }
        }
    }

    /** BR09: sales close when the showtime starts. */
    public boolean isOpenForSalesAt(Instant now) {
        return now.isBefore(startsAt);
    }

    /** BR20: two showtimes in the same room cannot overlap. */
    public boolean overlaps(Showtime other) {
        return roomId.equals(other.roomId)
                && startsAt.isBefore(other.endsAt)
                && other.startsAt.isBefore(endsAt);
    }

    /** BR14: the half-price ticket (meia-entrada) costs half of the full price. */
    public Money halfPrice() {
        return price.half();
    }

    public UUID id() {
        return id;
    }

    public UUID movieId() {
        return movieId;
    }

    public UUID roomId() {
        return roomId;
    }

    public Instant startsAt() {
        return startsAt;
    }

    public Instant endsAt() {
        return endsAt;
    }

    public ShowtimeFormat format() {
        return format;
    }

    public AudioType audio() {
        return audio;
    }

    public Money price() {
        return price;
    }

    public List<ShowtimeSeat> seats() {
        return seats;
    }
}
