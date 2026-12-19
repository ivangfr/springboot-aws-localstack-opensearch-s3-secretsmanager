package com.ivanfranchin.movieapi.movie.model;

public record MovieHit(String index, String id, Double score, Movie source) {
}
