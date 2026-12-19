package com.ivanfranchin.movieapi.movie.rest.dto;

import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.movie.model.MovieHit;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchResponseTest {

    @Test
    void fromMapsMovieHits() {
        Movie movie = movie("tt0106489");

        SearchResponse response = SearchResponse.from(List.of(
                new MovieHit("movies", "tt0106489", 1.5, movie)));

        assertThat(response.error()).isNull();
        assertThat(response.hits()).hasSize(1);
        assertThat(response.hits().getFirst().index()).isEqualTo("movies");
        assertThat(response.hits().getFirst().id()).isEqualTo("tt0106489");
        assertThat(response.hits().getFirst().score()).isEqualTo(1.5);
        assertThat(response.hits().getFirst().source()).isSameAs(movie);
    }

    @Test
    void toMovieListReturnsSources() {
        Movie first = movie("tt0106489");
        Movie second = movie("tt0133093");
        SearchResponse response = SearchResponse.from(List.of(
                new MovieHit("movies", "tt0106489", 1.0, first),
                new MovieHit("movies", "tt0133093", 2.0, second)));

        List<Movie> result = SearchResponse.toMovieList(response);

        assertThat(result).containsExactly(first, second);
    }

    @Test
    void toMovieListReturnsEmptyListWhenHitsAreNull() {
        SearchResponse response = SearchResponse.createError("boom");

        assertThat(SearchResponse.toMovieList(response)).isEmpty();
    }

    @Test
    void createErrorBuildsErrorResponse() {
        SearchResponse response = SearchResponse.createError("boom");

        assertThat(response.hits()).isNull();
        assertThat(response.error()).isNotNull();
        assertThat(response.error().message()).isEqualTo("boom");
    }

    private Movie movie(String imdb) {
        Movie movie = new Movie();
        movie.setImdb(imdb);
        movie.setTitle("Title " + imdb);
        return movie;
    }
}
