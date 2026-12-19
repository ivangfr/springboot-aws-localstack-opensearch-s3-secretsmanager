package com.ivanfranchin.movieapi.movie.model;

import com.ivanfranchin.movieapi.omdb.OmdbResponse;
import com.ivanfranchin.movieapi.movie.rest.dto.AddMovieRequest;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Clock;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Movie {

    private String imdb;
    private String title;
    private String poster;
    private String posterUrl;
    private String year;
    private String released;
    private String imdbRating;
    private String genre;
    private String runtime;
    private String director;
    private String writer;
    private String actors;
    private String plot;
    private String language;
    private String country;
    private String awards;
    private Long createdAt;

    public static Movie from(AddMovieRequest addMovieRequest) {
        return new Movie(
                addMovieRequest.imdb(),
                addMovieRequest.title(),
                null,
                addMovieRequest.posterUrl().toString(),
                addMovieRequest.year(),
                addMovieRequest.released(),
                addMovieRequest.imdbRating(),
                addMovieRequest.genre(),
                addMovieRequest.runtime(),
                addMovieRequest.director(),
                addMovieRequest.writer(),
                addMovieRequest.actors(),
                addMovieRequest.plot(),
                addMovieRequest.language(),
                addMovieRequest.country(),
                addMovieRequest.awards(),
                Clock.systemDefaultZone().millis()
        );
    }

    public static Movie from(OmdbResponse omdbResponse) {
        return new Movie(
                omdbResponse.getImdb(),
                omdbResponse.getTitle(),
                null,
                omdbResponse.getPosterUrl(),
                omdbResponse.getYear(),
                omdbResponse.getReleased(),
                omdbResponse.getImdbRating(),
                omdbResponse.getGenre(),
                omdbResponse.getRuntime(),
                omdbResponse.getDirector(),
                omdbResponse.getWriter(),
                omdbResponse.getActors(),
                omdbResponse.getPlot(),
                omdbResponse.getLanguage(),
                omdbResponse.getCountry(),
                omdbResponse.getAwards(),
                Clock.systemDefaultZone().millis()
        );
    }

}
