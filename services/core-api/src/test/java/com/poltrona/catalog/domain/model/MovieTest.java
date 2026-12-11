package com.poltrona.catalog.domain.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class MovieTest {

    @Test
    void aNewMovieIsInTheaters() {
        Movie movie = Movie.nowPlaying(550, "Clube da Luta", "Sinopse", "/poster.jpg", 139, "18");

        assertThat(movie.tmdbId()).isEqualTo(550);
        assertThat(movie.runtime()).isEqualTo(Duration.ofMinutes(139));
        assertThat(movie.isInTheaters()).isTrue();
    }

    @Test
    void requiresAPositiveRuntime() {
        assertThatThrownBy(() -> Movie.nowPlaying(550, "Clube da Luta", "Sinopse", "/poster.jpg", 0, "18"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void leavesTheaters() {
        Movie movie = Movie.nowPlaying(550, "Clube da Luta", "Sinopse", "/poster.jpg", 139, "18");

        movie.leaveTheaters();

        assertThat(movie.isInTheaters()).isFalse();
    }

    @Test
    void refreshingUpdatesTheDetailsAndBringsTheMovieBackToTheaters() {
        Movie movie = Movie.nowPlaying(550, "Clube da Luta", "Sinopse", "/poster.jpg", 139, "18");
        movie.leaveTheaters();

        movie.refresh("Clube da Luta (Remasterizado)", "Nova sinopse", "/novo.jpg", 140, "16");

        assertThat(movie.title()).isEqualTo("Clube da Luta (Remasterizado)");
        assertThat(movie.synopsis()).isEqualTo("Nova sinopse");
        assertThat(movie.posterPath()).isEqualTo("/novo.jpg");
        assertThat(movie.runtime()).isEqualTo(Duration.ofMinutes(140));
        assertThat(movie.ageRating()).isEqualTo("16");
        assertThat(movie.isInTheaters()).isTrue();
    }
}
