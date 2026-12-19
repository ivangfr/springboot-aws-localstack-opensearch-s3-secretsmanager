package com.ivanfranchin.movieapi.aws;

import com.ivanfranchin.movieapi.movie.exception.OpenSearchServiceException;
import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.movie.model.MovieHit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.OpenSearchException;
import org.opensearch.client.opensearch._types.Refresh;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch.core.GetResponse;
import org.opensearch.client.opensearch.core.IndexRequest;
import org.opensearch.client.opensearch.core.IndexResponse;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.List;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
@Service
public class OpenSearchService {

    private final OpenSearchClient openSearchClient;
    private final AwsProperties awsProperties;
    private final PosterService posterService;

    public Optional<Movie> getMovie(String imdb) {
        try {
            GetResponse<Movie> getResponse = openSearchClient.get(
                    get -> get.index(awsProperties.getOpensearch().getIndexes()).id(imdb), Movie.class);
            return getResponse.found() ? Optional.ofNullable(getResponse.source()) : Optional.empty();
        } catch (IOException | OpenSearchException e) {
            String errorMessage = String.format("An exception occurred while getting document with imdb '%s'. %s", imdb, e.getMessage());
            throw new OpenSearchServiceException(errorMessage, e);
        }
    }

    public List<MovieHit> searchMovies(String title) {
        try {
            SearchResponse<Movie> searchResponse = openSearchClient.search(search -> {
                search.index(awsProperties.getOpensearch().getIndexes())
                        .size(50)
                        .sort(sort -> sort.field(field -> field.field("createdAt").order(SortOrder.Asc)));
                if (StringUtils.hasText(title)) {
                    search.query(query -> query.match(match -> match
                            .field("title")
                            .query(FieldValue.of(title))));
                }
                return search;
            }, Movie.class);
            return searchResponse.hits().hits().stream()
                    .map(hit -> new MovieHit(hit.index(), hit.id(), hit.score(), hit.source()))
                    .toList();
        } catch (IOException | OpenSearchException e) {
            String errorMessage = String.format("An exception occurred while searching for title '%s'. %s", title, e.getMessage());
            throw new OpenSearchServiceException(errorMessage, e);
        }
    }

    public Movie saveMovie(Movie movie) {
        try {
            handlePoster(movie);
            IndexRequest<Movie> indexRequest = new IndexRequest.Builder<Movie>()
                    .index(awsProperties.getOpensearch().getIndexes())
                    .id(movie.getImdb())
                    .document(movie)
                    .refresh(Refresh.WaitFor)
                    .build();
            IndexResponse indexResponse = openSearchClient.index(indexRequest);
            log.info("Document for '{}' {} successfully in OpenSearch!", movie, indexResponse.result());
            return movie;
        } catch (IOException | OpenSearchException e) {
            String errorMessage = String.format("An exception occurred while indexing '%s'. %s", movie, e.getMessage());
            throw new OpenSearchServiceException(errorMessage, e);
        }
    }

    private void handlePoster(Movie movie) {
        String poster = posterService.getPosterNotAvailableUrl();
        if (movie.getPoster() != null) {
            poster = movie.getPoster();
        } else if (movie.getPosterUrl() != null) {
            URL posterUrl = validateAndGetUrl(movie.getPosterUrl());
            if (posterUrl != null) {
                Optional<String> filePathOptional = posterService.downloadFile(posterUrl, movie.getImdb());
                poster = filePathOptional.isPresent() ?
                        posterService.uploadFile(new File(filePathOptional.get())) : posterService.getPosterNotAvailableUrl();
                movie.setPosterUrl(null);
            }
        }
        movie.setPoster(poster);
    }

    private URL validateAndGetUrl(String url) {
        if (StringUtils.hasText(url)) {
            try {
                return new URI(url).toURL();
            } catch (URISyntaxException e) {
                log.error("Invalid URL syntax: {}", e.getMessage());
            } catch (MalformedURLException e) {
                log.error("Malformed URL: {}", e.getMessage());
            }
        }
        return null;
    }
}
