package com.ivanfranchin.movieui.movie;

import com.ivanfranchin.movieui.client.MovieApiClient;
import com.ivanfranchin.movieui.movie.dto.SearchResponse;
import com.ivanfranchin.movieui.movie.model.Movie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MovieService.class)
class MovieServiceTest {

    @MockitoBean
    private MovieApiClient movieApiClient;

    @Autowired
    private MovieService movieService;

    @Test
    void getMovieReturnsMovie() {
        Movie movie = movie("tt0133093");
        when(movieApiClient.getMovie("tt0133093")).thenReturn(movie);

        Optional<Movie> result = movieService.getMovie("tt0133093");

        assertThat(result).containsSame(movie);
    }

    @Test
    void getMovieReturnsEmptyWhenClientFails() {
        when(movieApiClient.getMovie("tt0133093")).thenThrow(new RuntimeException("boom"));

        Optional<Movie> result = movieService.getMovie("tt0133093");

        assertThat(result).isEmpty();
    }

    @Test
    void getMoviesSearchesWithoutTitle() {
        Movie movie = movie("tt0133093");
        when(movieApiClient.searchMovies(""))
                .thenReturn(new SearchResponse(List.of(
                        new SearchResponse.Hit("movies", "tt0133093", 1.0, movie)), null));

        List<Movie> result = movieService.getMovies();

        assertThat(result).containsExactly(movie);
        verify(movieApiClient).searchMovies("");
    }

    @Test
    void searchMoviesMapsHits() {
        Movie movie = movie("tt0133093");
        when(movieApiClient.searchMovies("Matrix"))
                .thenReturn(new SearchResponse(List.of(
                        new SearchResponse.Hit("movies", "tt0133093", 1.0, movie)), null));

        List<Movie> result = movieService.searchMovies("Matrix");

        assertThat(result).containsExactly(movie);
    }

    @Test
    void searchMoviesReturnsEmptyListWhenClientFails() {
        when(movieApiClient.searchMovies("Matrix")).thenThrow(new RuntimeException("boom"));

        List<Movie> result = movieService.searchMovies("Matrix");

        assertThat(result).isEmpty();
    }

    private Movie movie(String imdb) {
        return new Movie(imdb, "The Matrix", null, null, null, null, null, null,
                null, null, null, null, null, null, null, 1L);
    }
}
