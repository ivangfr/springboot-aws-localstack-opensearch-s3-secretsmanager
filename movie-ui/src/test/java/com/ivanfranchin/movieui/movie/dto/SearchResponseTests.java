package com.ivanfranchin.movieui.movie.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ivanfranchin.movieui.movie.model.Movie;
import java.util.List;
import org.junit.jupiter.api.Test;

class SearchResponseTests {

  @Test
  void toMovieListReturnsSources() {
    Movie first = movie("tt0106489");
    Movie second = movie("tt0133093");
    SearchResponse response =
        new SearchResponse(
            List.of(
                new SearchResponse.Hit("movies", "tt0106489", 1.0, first),
                new SearchResponse.Hit("movies", "tt0133093", 2.0, second)),
            null);

    List<Movie> result = SearchResponse.toMovieList(response);

    assertThat(result).containsExactly(first, second);
  }

  @Test
  void toMovieListReturnsEmptyListWhenHitsAreNull() {
    SearchResponse response = new SearchResponse();

    assertThat(SearchResponse.toMovieList(response)).isEmpty();
  }

  private Movie movie(String imdb) {
    return new Movie(
        imdb,
        "Title " + imdb,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        null,
        1L);
  }
}
