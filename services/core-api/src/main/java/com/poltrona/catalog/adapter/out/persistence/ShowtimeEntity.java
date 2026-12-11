package com.poltrona.catalog.adapter.out.persistence;

import com.poltrona.catalog.domain.model.AudioType;
import com.poltrona.catalog.domain.model.Showtime;
import com.poltrona.catalog.domain.model.ShowtimeFormat;
import com.poltrona.shared.domain.Money;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "showtime")
class ShowtimeEntity {

    @Id
    private UUID id;

    @Column(name = "movie_id", nullable = false)
    private UUID movieId;

    @Column(name = "room_id", nullable = false)
    private UUID roomId;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ShowtimeFormat format;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AudioType audio;

    @Column(name = "price_cents", nullable = false)
    private long priceCents;

    // The aggregate is always used whole, so its seats are loaded with it.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "showtime_id", nullable = false, updatable = false)
    private List<ShowtimeSeatEntity> seats = new ArrayList<>();

    protected ShowtimeEntity() {
    }

    static ShowtimeEntity from(Showtime showtime) {
        ShowtimeEntity entity = new ShowtimeEntity();
        entity.id = showtime.id();
        entity.movieId = showtime.movieId();
        entity.roomId = showtime.roomId();
        entity.startsAt = showtime.startsAt();
        entity.endsAt = showtime.endsAt();
        entity.format = showtime.format();
        entity.audio = showtime.audio();
        entity.priceCents = showtime.price().cents();
        entity.seats = new ArrayList<>(showtime.seats().stream().map(ShowtimeSeatEntity::from).toList());
        return entity;
    }

    Showtime toDomain() {
        return Showtime.restore(id, movieId, roomId, startsAt, endsAt, format, audio, Money.ofCents(priceCents),
                seats.stream().map(ShowtimeSeatEntity::toDomain).toList());
    }
}
