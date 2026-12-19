package com.ivanfranchin.movieapi.aws;

import com.ivanfranchin.movieapi.movie.exception.OpenSearchServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch.core.GetResponse;
import org.opensearch.client.opensearch.core.IndexRequest;
import org.opensearch.client.opensearch.core.IndexResponse;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
@Service
public class OpenSearchService {

    private final OpenSearchClient openSearchClient;
    private final AwsProperties awsProperties;
    private final PosterService posterService;

    @SuppressWarnings("unchecked")
    public Map<String, Object> getMovie(String imdb) {
        try {
            GetResponse<Map> getResponse = openSearchClient.get(
                    get -> get.index(awsProperties.getOpensearch().getIndexes()).id(imdb), Map.class);
            return getResponse.source();
        } catch (Exception e) {
            String errorMessage = String.format("An exception occurred while getting document with imdb '%s'. %s", imdb, e.getMessage());
            throw new OpenSearchServiceException(errorMessage, e);
        }
    }

    public SearchResponse<Map> searchMovies(String title) {
        try {
            return openSearchClient.search(search -> {
                search.index(awsProperties.getOpensearch().getIndexes())
                        .size(50)
                        .sort(sort -> sort.field(field -> field.field("createdAt")));
                if (StringUtils.hasText(title)) {
                    search.query(query -> query.match(match -> match
                            .field("title")
                            .query(FieldValue.of(title))));
                }
                return search;
            }, Map.class);
        } catch (Exception e) {
            String errorMessage = String.format("An exception occurred while searching for title '%s'. %s", title, e.getMessage());
            throw new OpenSearchServiceException(errorMessage, e);
        }
    }

    public Map<String, Object> saveMovie(Map<String, Object> movieMap) {
        try {
            handlePoster(movieMap);
            IndexRequest<Map<String, Object>> indexRequest = new IndexRequest.Builder<Map<String, Object>>()
                    .index(awsProperties.getOpensearch().getIndexes())
                    .id(String.valueOf(movieMap.get("imdb")))
                    .document(movieMap)
                    .build();
            IndexResponse indexResponse = openSearchClient.index(indexRequest);
            log.info("Document for '{}' {} successfully in ES!", movieMap, indexResponse.result());
            // We could have set back to the movieMap the indexResponse.getId() value
            // However, the imdb is already the id so, we keep the same movieMap
            return movieMap;
        } catch (Exception e) {
            String errorMessage = String.format("An exception occurred while indexing '%s'. %s", movieMap, e.getMessage());
            throw new OpenSearchServiceException(errorMessage, e);
        }
    }

    private void handlePoster(Map<String, Object> movieMap) {
        String poster = posterService.getPosterNotAvailableUrl();
        if (movieMap.containsKey("poster") && movieMap.get("poster") != null) {
            poster = String.valueOf(movieMap.get("poster"));
        } else if (movieMap.containsKey("posterUrl")) {
            Object posterUrlObj = movieMap.get("posterUrl");
            if ((posterUrlObj instanceof URL || posterUrlObj instanceof String)) {
                URL posterUrl = posterUrlObj instanceof URL ?
                        (URL) posterUrlObj : validateAndGetUrl((String) posterUrlObj);
                if (posterUrl != null) {
                    String imdb = String.valueOf(movieMap.get("imdb"));
                    Optional<String> filePathOptional = posterService.downloadFile(posterUrl, imdb);
                    poster = filePathOptional.isPresent() ?
                            posterService.uploadFile(new File(filePathOptional.get())) : posterService.getPosterNotAvailableUrl();
                    movieMap.remove("posterUrl");
                }
            }
        }
        movieMap.put("poster", poster);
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
