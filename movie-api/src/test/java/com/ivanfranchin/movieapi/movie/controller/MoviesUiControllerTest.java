package com.ivanfranchin.movieapi.movie.controller;

import com.ivanfranchin.movieapi.aws.PosterService;
import com.ivanfranchin.movieapi.movie.MovieService;
import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.omdb.OmdbApiClient;
import com.ivanfranchin.movieapi.omdb.OmdbApiProperties;
import com.ivanfranchin.movieapi.omdb.OmdbResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MoviesUiController.class)
class MoviesUiControllerTest {

    private static final RequestPostProcessor PUT = request -> {
        request.setMethod("PUT");
        return request;
    };

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovieService movieService;

    @MockitoBean
    private PosterService posterService;

    @MockitoBean
    private OmdbApiClient omdbApiClient;

    @MockitoBean
    private OmdbApiProperties omdbApiProperties;

    @Test
    void getHomeRedirectsToMovies() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"));
    }

    @Test
    void getMoviesAddsAttributes() throws Exception {
        Movie movie = movie("tt0133093");
        when(movieService.getMovies()).thenReturn(List.of(movie));

        mockMvc.perform(get("/movies"))
                .andExpect(status().isOk())
                .andExpect(view().name("movies"))
                .andExpect(model().attribute("movies", List.of(movie)));
    }

    @Test
    void getMovieShowsDetailWhenFound() throws Exception {
        Movie movie = movie("tt0133093");
        when(movieService.getMovie("tt0133093")).thenReturn(Optional.of(movie));

        mockMvc.perform(get("/movies/tt0133093"))
                .andExpect(status().isOk())
                .andExpect(view().name("movieDetail"))
                .andExpect(model().attribute("movie", movie));
    }

    @Test
    void getMovieRedirectsWhenNotFound() throws Exception {
        when(movieService.getMovie("missing")).thenReturn(Optional.empty());

        mockMvc.perform(get("/movies/missing"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"));
    }

    @Test
    void putMovieUpdatesAndRedirectsWithMessage() throws Exception {
        Movie movie = movie("tt0133093");
        MockMultipartFile poster = new MockMultipartFile(
                "posterFile", "poster.jpg", MediaType.IMAGE_JPEG_VALUE, "poster".getBytes());
        when(posterService.uploadFile(any(MultipartFile.class))).thenReturn("poster.jpg");
        when(movieService.saveMovie(any(Movie.class))).thenReturn(movie);

        mockMvc.perform(multipart("/movies")
                        .file(poster)
                        .param("imdb", "tt0133093")
                        .param("title", "The Matrix")
                        .with(PUT))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(flash().attribute("message", "Movie 'The Matrix' updated successfully!"));
    }

    @Test
    void putMovieRedirectsWithErrorWhenSaveFails() throws Exception {
        MockMultipartFile poster = new MockMultipartFile(
                "posterFile", "poster.jpg", MediaType.IMAGE_JPEG_VALUE, "poster".getBytes());
        when(movieService.saveMovie(any(Movie.class))).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(multipart("/movies")
                        .file(poster)
                        .param("imdb", "tt0133093")
                        .param("title", "The Matrix")
                        .with(PUT))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(flash().attribute("error", "An error occurred while updating movie 'The Matrix'!"));
    }

    @Test
    void postMovieAddsAndRedirectsWithMessage() throws Exception {
        Movie movie = movie("tt0133093");
        when(movieService.saveMovie(any(Movie.class))).thenReturn(movie);

        mockMvc.perform(post("/movies")
                        .param("action", "add")
                        .param("imdb", "tt0133093")
                        .param("title", "The Matrix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(flash().attribute("message", "Movie 'The Matrix' added successfully!"));
    }

    @Test
    void postMovieCancelRedirectsWithoutSaving() throws Exception {
        mockMvc.perform(post("/movies").param("action", "cancel"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"));

        verify(movieService, never()).saveMovie(any());
    }

    @Test
    void searchMoviesRedirectsWhenTextIsBlank() throws Exception {
        mockMvc.perform(post("/movies/search").param("text", " "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"));

        verify(omdbApiClient, never()).getMovieByTitle(any(), any());
    }

    @Test
    void searchMoviesRedirectsWithErrorWhenOmdbFails() throws Exception {
        when(omdbApiProperties.getApiKey()).thenReturn("key");
        when(omdbApiClient.getMovieByTitle(eq("key"), eq("Matrix")))
                .thenThrow(new RuntimeException("omdb down"));

        mockMvc.perform(post("/movies/search").param("text", "Matrix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(flash().attribute("error",
                        "An error occurred while searching for title containing 'Matrix' in OMDb API! Error message: omdb down"));
    }

    @Test
    void searchMoviesRedirectsWhenOmdbFindsNothing() throws Exception {
        when(omdbApiProperties.getApiKey()).thenReturn("key");
        when(omdbApiClient.getMovieByTitle(eq("key"), eq("Matrix")))
                .thenReturn(new OmdbResponse("False"));

        mockMvc.perform(post("/movies/search").param("text", "Matrix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(flash().attribute("error", "No movies with title containing 'Matrix' were found!"));
    }

    @Test
    void searchMoviesShowsResults() throws Exception {
        OmdbResponse response = new OmdbResponse("True");
        response.setImdb("tt0133093");
        response.setTitle("The Matrix");
        when(omdbApiProperties.getApiKey()).thenReturn("key");
        when(omdbApiClient.getMovieByTitle(eq("key"), eq("Matrix"))).thenReturn(response);

        mockMvc.perform(post("/movies/search").param("text", "Matrix"))
                .andExpect(status().isOk())
                .andExpect(view().name("movies"))
                .andExpect(model().attribute("omdbResponse", response))
                .andExpect(model().attribute("addOmdbResponse", response));
    }

    private Movie movie(String imdb) {
        Movie movie = new Movie();
        movie.setImdb(imdb);
        movie.setTitle("The Matrix");
        movie.setCreatedAt(1L);
        return movie;
    }
}
