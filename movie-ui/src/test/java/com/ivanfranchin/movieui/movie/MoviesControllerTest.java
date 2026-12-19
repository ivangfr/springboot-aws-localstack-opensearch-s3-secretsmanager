package com.ivanfranchin.movieui.movie;

import com.ivanfranchin.movieui.movie.model.Movie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MoviesController.class)
class MoviesControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovieService movieService;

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
    void searchMoviesRedirectsWhenTextIsBlank() throws Exception {
        mockMvc.perform(post("/movies/search").param("text", " "))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"));

        verify(movieService, never()).searchMovies(any());
    }

    @Test
    void searchMoviesRedirectsWhenNoMoviesWereFound() throws Exception {
        when(movieService.searchMovies("Matrix")).thenReturn(List.of());

        mockMvc.perform(post("/movies/search").param("text", "Matrix"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/movies"))
                .andExpect(flash().attribute("message",
                        "No movies with title containing 'Matrix' were found!"));
    }

    @Test
    void searchMoviesShowsResults() throws Exception {
        Movie movie = movie("tt0133093");
        when(movieService.searchMovies("Matrix")).thenReturn(List.of(movie));

        mockMvc.perform(post("/movies/search").param("text", "Matrix"))
                .andExpect(status().isOk())
                .andExpect(view().name("movies"))
                .andExpect(model().attribute("movies", List.of(movie)));
    }

    private Movie movie(String imdb) {
        return new Movie(imdb, "The Matrix", null, null, null, null, null, null,
                null, null, null, null, null, null, null, 1L);
    }
}
