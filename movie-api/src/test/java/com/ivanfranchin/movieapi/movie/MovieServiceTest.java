package com.ivanfranchin.movieapi.movie;

import com.ivanfranchin.movieapi.aws.OpenSearchService;
import com.ivanfranchin.movieapi.movie.exception.MovieNotFoundException;
import com.ivanfranchin.movieapi.movie.exception.OpenSearchServiceException;
import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.movie.model.MovieHit;
import com.ivanfranchin.movieapi.movie.rest.dto.SearchResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = MovieService.class)
class MovieServiceTest {

    @MockitoBean
    private OpenSearchService openSearchService;

    @Autowired
    private MovieService movieService;

    @Test
    void getMovieDelegatesToOpenSearchService() {
        Movie movie = movie("tt0106489");
        when(openSearchService.getMovie("tt0106489")).thenReturn(Optional.of(movie));

        Optional<Movie> result = movieService.getMovie("tt0106489");

        assertThat(result).containsSame(movie);
    }

    @Test
    void validateAndGetMovieReturnsMovieWhenFound() {
        Movie movie = movie("tt0106489");
        when(openSearchService.getMovie("tt0106489")).thenReturn(Optional.of(movie));

        Movie result = movieService.validateAndGetMovie("tt0106489");

        assertThat(result).isSameAs(movie);
    }

    @Test
    void validateAndGetMovieThrowsWhenNotFound() {
        when(openSearchService.getMovie("tt0106489")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> movieService.validateAndGetMovie("tt0106489"))
                .isInstanceOf(MovieNotFoundException.class)
                .hasMessageContaining("tt0106489");
    }

    @Test
    void searchMoviesMapsOpenSearchHits() {
        Movie movie = movie("tt0106489");
        when(openSearchService.searchMovies("Matrix"))
                .thenReturn(List.of(new MovieHit("movies", "tt0106489", 1.5, movie)));

        SearchResponse result = movieService.searchMovies("Matrix");

        assertThat(result.error()).isNull();
        assertThat(result.hits()).hasSize(1);
        assertThat(result.hits().getFirst().index()).isEqualTo("movies");
        assertThat(result.hits().getFirst().id()).isEqualTo("tt0106489");
        assertThat(result.hits().getFirst().score()).isEqualTo(1.5);
        assertThat(result.hits().getFirst().source()).isSameAs(movie);
    }

    @Test
    void searchMoviesReturnsErrorResponseWhenOpenSearchFails() {
        when(openSearchService.searchMovies("Matrix"))
                .thenThrow(new OpenSearchServiceException("boom", new IOException("io")));

        SearchResponse result = movieService.searchMovies("Matrix");

        assertThat(result.hits()).isNull();
        assertThat(result.error()).isNotNull();
        assertThat(result.error().message()).isEqualTo("boom");
    }

    @Test
    void getMoviesReturnsSourcesFromSearchResponse() {
        Movie first = movie("tt0106489");
        Movie second = movie("tt0133093");
        when(openSearchService.searchMovies(null)).thenReturn(List.of(
                new MovieHit("movies", "tt0106489", 1.0, first),
                new MovieHit("movies", "tt0133093", 2.0, second)));

        List<Movie> result = movieService.getMovies();

        assertThat(result).containsExactly(first, second);
    }

    @Test
    void saveMovieDelegatesToOpenSearchService() {
        Movie movie = movie("tt0106489");
        when(openSearchService.saveMovie(movie)).thenReturn(movie);

        Movie result = movieService.saveMovie(movie);

        assertThat(result).isSameAs(movie);
        verify(openSearchService).saveMovie(movie);
    }

    private Movie movie(String imdb) {
        Movie movie = new Movie();
        movie.setImdb(imdb);
        movie.setTitle("Title " + imdb);
        return movie;
    }
}
