package com.ivanfranchin.movieapi.movie.model;

import com.ivanfranchin.movieapi.movie.rest.dto.AddMovieRequest;
import com.ivanfranchin.movieapi.omdb.OmdbResponse;
import org.junit.jupiter.api.Test;

import java.net.MalformedURLException;
import java.net.URL;

import static org.assertj.core.api.Assertions.assertThat;

class MovieTest {

    @Test
    void fromAddMovieRequestMapsFields() throws MalformedURLException {
        AddMovieRequest request = new AddMovieRequest(
                "tt0106489", "A Bronx Tale", new URL("https://example.com/poster.jpg"),
                "1993", "01 Oct 1993", "7.8", "Crime, Drama", "121 min",
                "Robert De Niro", "Chazz Palminteri", "Robert De Niro, Chazz Palminteri",
                "A father becomes worried when a local gangster befriends his son.",
                "English, Italian", "United States", "1 win & 3 nominations");

        Movie movie = Movie.from(request);

        assertThat(movie.getImdb()).isEqualTo("tt0106489");
        assertThat(movie.getTitle()).isEqualTo("A Bronx Tale");
        assertThat(movie.getPoster()).isNull();
        assertThat(movie.getPosterUrl()).isEqualTo("https://example.com/poster.jpg");
        assertThat(movie.getYear()).isEqualTo("1993");
        assertThat(movie.getReleased()).isEqualTo("01 Oct 1993");
        assertThat(movie.getImdbRating()).isEqualTo("7.8");
        assertThat(movie.getGenre()).isEqualTo("Crime, Drama");
        assertThat(movie.getRuntime()).isEqualTo("121 min");
        assertThat(movie.getDirector()).isEqualTo("Robert De Niro");
        assertThat(movie.getWriter()).isEqualTo("Chazz Palminteri");
        assertThat(movie.getActors()).isEqualTo("Robert De Niro, Chazz Palminteri");
        assertThat(movie.getPlot()).isEqualTo("A father becomes worried when a local gangster befriends his son.");
        assertThat(movie.getLanguage()).isEqualTo("English, Italian");
        assertThat(movie.getCountry()).isEqualTo("United States");
        assertThat(movie.getAwards()).isEqualTo("1 win & 3 nominations");
        assertThat(movie.getCreatedAt()).isNotNull();
    }

    @Test
    void fromOmdbResponseMapsFields() {
        OmdbResponse response = new OmdbResponse();
        response.setImdb("tt0133093");
        response.setTitle("The Matrix");
        response.setPosterUrl("https://example.com/matrix.jpg");
        response.setYear("1999");
        response.setReleased("31 Mar 1999");
        response.setImdbRating("8.7");
        response.setGenre("Action, Sci-Fi");
        response.setRuntime("136 min");
        response.setDirector("Lana Wachowski, Lilly Wachowski");
        response.setWriter("Lana Wachowski, Lilly Wachowski");
        response.setActors("Keanu Reeves, Laurence Fishburne");
        response.setPlot("A computer hacker learns the truth.");
        response.setLanguage("English");
        response.setCountry("United States");
        response.setAwards("Won 4 Oscars.");

        Movie movie = Movie.from(response);

        assertThat(movie.getImdb()).isEqualTo("tt0133093");
        assertThat(movie.getTitle()).isEqualTo("The Matrix");
        assertThat(movie.getPoster()).isNull();
        assertThat(movie.getPosterUrl()).isEqualTo("https://example.com/matrix.jpg");
        assertThat(movie.getYear()).isEqualTo("1999");
        assertThat(movie.getReleased()).isEqualTo("31 Mar 1999");
        assertThat(movie.getImdbRating()).isEqualTo("8.7");
        assertThat(movie.getGenre()).isEqualTo("Action, Sci-Fi");
        assertThat(movie.getRuntime()).isEqualTo("136 min");
        assertThat(movie.getDirector()).isEqualTo("Lana Wachowski, Lilly Wachowski");
        assertThat(movie.getWriter()).isEqualTo("Lana Wachowski, Lilly Wachowski");
        assertThat(movie.getActors()).isEqualTo("Keanu Reeves, Laurence Fishburne");
        assertThat(movie.getPlot()).isEqualTo("A computer hacker learns the truth.");
        assertThat(movie.getLanguage()).isEqualTo("English");
        assertThat(movie.getCountry()).isEqualTo("United States");
        assertThat(movie.getAwards()).isEqualTo("Won 4 Oscars.");
        assertThat(movie.getCreatedAt()).isNotNull();
    }
}
