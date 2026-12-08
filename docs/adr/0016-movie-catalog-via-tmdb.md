# ADR 0016: Movie catalog via TMDB

- **Status:** Accepted
- **Date:** 2026-12-08

## Context

With the cinema focus ([ADR 0015](0015-cinema-domain.md)), the system needs real movies (title, synopsis, poster, runtime, age rating). There is no public API for **showtimes and rooms** of Brazilian cinemas (Ingresso.com does not publish one; ANCINE's web service is for exhibitors to **submit** data). For **movies**, however, TMDB (The Movie Database) has a free API for non-commercial use, with a now-playing endpoint per country.

## Decision

1. **Movies come from TMDB**; cinemas, rooms and showtimes are ours (seed + showtime schedule generator).
2. The `catalog` module defines the `MovieCatalogProvider` output port, with two adapters:
   - `TmdbMovieCatalogProvider`: calls `GET /3/movie/now_playing?region=BR&language=pt-BR` and, for each movie, the details (runtime and Brazilian age rating in `release_dates`).
   - `FixtureMovieCatalogProvider`: fixed list of movies in a JSON file in the project, with local posters. Used in tests and when `TMDB_API_KEY` is not set (same idea as the fake payment gateway).
3. A **sync job** (at startup and once a day) *upserts* the movies into the `movie` table, identified by `tmdbId`. Movies that left theaters get `inTheaters = false`; their data and already sold showtimes do not change.
4. **The site never depends on TMDB in real time**: listing, showtimes and reservations read only the local database. If TMDB goes down, the catalog becomes stale, but sales continue.
5. Posters are served by TMDB's image CDN (`image.tmdb.org`); the backend stores only the `posterPath`.
6. The frontend shows the **attribution required** by TMDB's terms (logo and a notice that the product uses the TMDB API without being endorsed by it).

## Alternatives considered

- **Movies entered by hand in the seed**: simple, but the catalog gets stale and loses the value of showing an external integration.
- **Paid showtime APIs (MovieGlu, International Showtimes)**: paid, with little coverage of Brazil and no seat maps.
- **Scraping the Ingresso.com website**: fragile and probably against the terms of use.
- **OMDb**: has metadata, but no "now playing in Brazil" list and no Portuguese texts.

## Consequences

- ✅ Real catalog, in Portuguese, at no cost.
- ✅ One more example of a port + interchangeable adapters in the hexagonal architecture.
- ✅ Works offline and in tests with the fixture adapter.
- ⚠️ Use restricted to non-commercial purposes and with attribution: acceptable for a portfolio.
- ✅ The `region=BR` filter of `now_playing` was validated with the real key on 2026-12-08: it returns the movies now playing in Brazil, in Portuguese.
- ⚠️ Runtime and age rating may be empty for some movies; the adapter applies default values (e.g. 120 min, "L") and logs a warning.
