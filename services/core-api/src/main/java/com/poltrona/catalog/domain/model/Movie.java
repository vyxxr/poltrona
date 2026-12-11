package com.poltrona.catalog.domain.model;

import java.time.Duration;
import java.util.UUID;

/** A movie imported from TMDB (ADR 0016), identified there by {@code tmdbId}. */
public class Movie {

    private final UUID id;
    private final long tmdbId;
    private String title;
    private String synopsis;
    private String posterPath;
    private int runtimeMinutes;
    private String ageRating;
    private boolean inTheaters;

    private Movie(UUID id, long tmdbId, String title, String synopsis, String posterPath, int runtimeMinutes,
                  String ageRating, boolean inTheaters) {
        requirePositive(runtimeMinutes);
        this.id = id;
        this.tmdbId = tmdbId;
        this.title = title;
        this.synopsis = synopsis;
        this.posterPath = posterPath;
        this.runtimeMinutes = runtimeMinutes;
        this.ageRating = ageRating;
        this.inTheaters = inTheaters;
    }

    public static Movie nowPlaying(long tmdbId, String title, String synopsis, String posterPath, int runtimeMinutes,
                                   String ageRating) {
        return new Movie(UUID.randomUUID(), tmdbId, title, synopsis, posterPath, runtimeMinutes, ageRating, true);
    }

    /** Rebuilds a movie as it was saved. */
    public static Movie restore(UUID id, long tmdbId, String title, String synopsis, String posterPath,
                                int runtimeMinutes, String ageRating, boolean inTheaters) {
        return new Movie(id, tmdbId, title, synopsis, posterPath, runtimeMinutes, ageRating, inTheaters);
    }

    /** The movie is in the now-playing list again, possibly with updated details. */
    public void refresh(String title, String synopsis, String posterPath, int runtimeMinutes, String ageRating) {
        requirePositive(runtimeMinutes);
        this.title = title;
        this.synopsis = synopsis;
        this.posterPath = posterPath;
        this.runtimeMinutes = runtimeMinutes;
        this.ageRating = ageRating;
        this.inTheaters = true;
    }

    /** BR24: its existing showtimes are not affected. */
    public void leaveTheaters() {
        inTheaters = false;
    }

    private static void requirePositive(int runtimeMinutes) {
        if (runtimeMinutes <= 0) {
            throw new IllegalArgumentException("A movie must have a runtime, got " + runtimeMinutes);
        }
    }

    public UUID id() {
        return id;
    }

    public long tmdbId() {
        return tmdbId;
    }

    public String title() {
        return title;
    }

    public String synopsis() {
        return synopsis;
    }

    public String posterPath() {
        return posterPath;
    }

    public Duration runtime() {
        return Duration.ofMinutes(runtimeMinutes);
    }

    public String ageRating() {
        return ageRating;
    }

    public boolean isInTheaters() {
        return inTheaters;
    }
}
