package com.ivanfranchin.movieapi.movie.rest;

import com.ivanfranchin.movieapi.aws.PosterService;
import com.ivanfranchin.movieapi.movie.MovieService;
import com.ivanfranchin.movieapi.movie.exception.MovieNotFoundException;
import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.movie.model.MovieHit;
import com.ivanfranchin.movieapi.movie.rest.dto.SearchResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MovieController.class)
class MovieControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovieService movieService;

    @MockitoBean
    private PosterService posterService;

    @Test
    void searchMovieReturnsHits() throws Exception {
        Movie movie = movie("tt0133093");
        when(movieService.searchMovies("Matrix"))
                .thenReturn(SearchResponse.from(List.of(
                        new MovieHit("movies", "tt0133093", 1.5, movie))));

        mockMvc.perform(get("/api/movies").param("title", "Matrix"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hits[0].index").value("movies"))
                .andExpect(jsonPath("$.hits[0].id").value("tt0133093"))
                .andExpect(jsonPath("$.hits[0].score").value(1.5))
                .andExpect(jsonPath("$.hits[0].source.title").value("The Matrix"));
    }

    @Test
    void searchMovieReturnsErrorPayload() throws Exception {
        when(movieService.searchMovies("Matrix"))
                .thenReturn(SearchResponse.createError("boom"));

        mockMvc.perform(get("/api/movies").param("title", "Matrix"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hits").doesNotExist())
                .andExpect(jsonPath("$.error.message").value("boom"));
    }

    @Test
    void getMovieReturnsMovie() throws Exception {
        when(movieService.validateAndGetMovie("tt0133093")).thenReturn(movie("tt0133093"));

        mockMvc.perform(get("/api/movies/tt0133093"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imdb").value("tt0133093"))
                .andExpect(jsonPath("$.title").value("The Matrix"));
    }

    @Test
    void getMovieReturnsNotFound() throws Exception {
        when(movieService.validateAndGetMovie("missing"))
                .thenThrow(new MovieNotFoundException("Movie with imdb 'missing' not found"));

        mockMvc.perform(get("/api/movies/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addMovieReturnsCreatedMovie() throws Exception {
        Movie movie = movie("tt0133093");
        when(movieService.saveMovie(any(Movie.class))).thenReturn(movie);

        mockMvc.perform(post("/api/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imdb": "tt0133093",
                                  "title": "The Matrix",
                                  "posterUrl": "https://example.com/matrix.jpg"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.imdb").value("tt0133093"))
                .andExpect(jsonPath("$.title").value("The Matrix"));
    }

    @Test
    void addMovieReturnsBadRequestWhenRequiredFieldsAreBlank() throws Exception {
        mockMvc.perform(post("/api/movies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "imdb": "",
                                  "title": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void uploadPosterReturnsUploadedFileAndSavesMovie() throws Exception {
        Movie movie = movie("tt0133093");
        MockMultipartFile poster = new MockMultipartFile(
                "poster", "poster.jpg", MediaType.IMAGE_JPEG_VALUE, "poster".getBytes());
        when(movieService.validateAndGetMovie("tt0133093")).thenReturn(movie);
        when(posterService.uploadFile(any(MultipartFile.class))).thenReturn("poster.jpg");
        when(movieService.saveMovie(movie)).thenReturn(movie);

        mockMvc.perform(multipart("/api/movies/tt0133093/uploadPoster").file(poster))
                .andExpect(status().isOk())
                .andExpect(content().string("poster.jpg"));

        verify(posterService).uploadFile(poster);
        verify(movieService).saveMovie(movie);
    }

    private Movie movie(String imdb) {
        Movie movie = new Movie();
        movie.setImdb(imdb);
        movie.setTitle("The Matrix");
        movie.setCreatedAt(1L);
        return movie;
    }
}
