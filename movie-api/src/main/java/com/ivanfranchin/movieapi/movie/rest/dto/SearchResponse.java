package com.ivanfranchin.movieapi.movie.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.movie.model.MovieHit;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@JsonInclude(Include.NON_NULL)
public record SearchResponse(List<Hit> hits, Error error) {

    public SearchResponse(List<Hit> hits) {
        this(hits, null);
    }

    public SearchResponse(Error error) {
        this(null, error);
    }

    public record Hit(String index, String id, Double score, Movie source) {
    }

    public record Error(String message) {
    }

    public static SearchResponse from(List<MovieHit> movieHits) {
        List<SearchResponse.Hit> hits = movieHits.stream()
                .map(movieHit -> new SearchResponse.Hit(
                        movieHit.index(),
                        movieHit.id(),
                        movieHit.score(),
                        movieHit.source()
                ))
                .collect(Collectors.toList());
        return new SearchResponse(hits);
    }

    public static List<Movie> toMovieList(SearchResponse searchResponse) {
        if (searchResponse.hits() == null) {
            return Collections.emptyList();
        }
        return searchResponse.hits()
                .stream()
                .map(SearchResponse.Hit::source)
                .collect(Collectors.toList());
    }

    public static SearchResponse createError(String errorMessage) {
        return new SearchResponse(new SearchResponse.Error(errorMessage));
    }
}
