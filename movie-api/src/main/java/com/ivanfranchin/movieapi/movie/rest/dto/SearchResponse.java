package com.ivanfranchin.movieapi.movie.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.ivanfranchin.movieapi.movie.model.Movie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@JsonInclude(Include.NON_NULL)
public record SearchResponse(List<Hit> hits, Error error) {

    public SearchResponse(List<Hit> hits) {
        this(hits, null);
    }

    public SearchResponse(Error error) {
        this(null, error);
    }

    public record Hit(String index, String id, Float score, Map<String, Object> source) {
    }

    public record Error(String message) {
    }

    @SuppressWarnings("unchecked")
    public static SearchResponse from(org.opensearch.client.opensearch.core.SearchResponse<Map> searchResponse) {
        List<SearchResponse.Hit> hits = new ArrayList<>();
        for (var searchHit : searchResponse.hits().hits()) {
            hits.add(new SearchResponse.Hit(
                    searchHit.index(),
                    searchHit.id(),
                    searchHit.score() == null ? null : searchHit.score().floatValue(),
                    searchHit.source()
            ));
        }
        return new SearchResponse(hits);
    }

    public static List<Movie> toMovieList(SearchResponse searchResponse) {
        if (searchResponse.hits() == null) {
            return Collections.emptyList();
        }
        return searchResponse.hits()
                .stream()
                .map(SearchResponse.Hit::source)
                .map(Movie::from)
                .collect(Collectors.toList());
    }

    public static SearchResponse createError(String errorMessage) {
        return new SearchResponse(new SearchResponse.Error(errorMessage));
    }
}
