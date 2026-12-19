package com.ivanfranchin.movieui.movie.dto;

import com.ivanfranchin.movieui.movie.model.Movie;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchResponseTest {

    @Test
    void toMovieListReturnsSources() {
        Movie first = movie("tt0106489");
        Movie second = movie("tt0133093");
        SearchResponse response = new SearchResponse(List.of(
                new SearchResponse.Hit("movies", "tt0106489", 1.0, first),
                new SearchResponse.Hit("movies", "tt0133093", 2.0, second)), null);

        List<Movie> result = SearchResponse.toMovieList(response);

        assertThat(result).containsExactly(first, second);
    }

    @Test
    void toMovieListReturnsEmptyListWhenHitsAreNull() {
        SearchResponse response = new SearchResponse();

        assertThat(SearchResponse.toMovieList(response)).isEmpty();
    }

    private Movie movie(String imdb) {
        return new Movie(imdb, "Title " + imdb, null, null, null, null, null, null,
                null, null, null, null, null, null, null, 1L);
    }
}
