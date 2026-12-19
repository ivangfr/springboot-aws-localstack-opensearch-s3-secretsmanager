package com.ivanfranchin.movieapi.aws;

import com.ivanfranchin.movieapi.movie.exception.OpenSearchServiceException;
import com.ivanfranchin.movieapi.movie.model.Movie;
import com.ivanfranchin.movieapi.movie.model.MovieHit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.OpenSearchException;
import org.opensearch.client.opensearch._types.Refresh;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.GetRequest;
import org.opensearch.client.opensearch.core.GetResponse;
import org.opensearch.client.opensearch.core.IndexRequest;
import org.opensearch.client.opensearch.core.IndexResponse;
import org.opensearch.client.opensearch.core.SearchRequest;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;
import org.opensearch.client.opensearch.core.search.TotalHitsRelation;
import org.opensearch.client.util.ObjectBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SuppressWarnings("unchecked")
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {OpenSearchService.class, OpenSearchServiceTest.TestConfig.class})
class OpenSearchServiceTest {

    private static final String INDEX = "movies";
    private static final String NOT_AVAILABLE_POSTER = "http://localhost:4566/bucket/not-available.jpg";

    @MockitoBean
    private OpenSearchClient openSearchClient;

    @MockitoBean
    private PosterService posterService;

    @Autowired
    private OpenSearchService openSearchService;

    @Test
    void getMovieReturnsMovieWhenDocumentIsFound() throws IOException {
        Movie movie = movie("tt0106489");
        when(openSearchClient.get(any(Function.class), eq(Movie.class)))
                .thenReturn(getResponse(true, movie));

        Optional<Movie> result = openSearchService.getMovie("tt0106489");

        assertThat(result).containsSame(movie);
    }

    @Test
    void getMovieBuildsRequestWithConfiguredIndexAndImdbId() throws IOException {
        ArgumentCaptor<Function<GetRequest.Builder, ObjectBuilder<GetRequest>>> requestCaptor =
                ArgumentCaptor.forClass(Function.class);
        when(openSearchClient.get(requestCaptor.capture(), eq(Movie.class)))
                .thenReturn(getResponse(true, movie("tt0106489")));

        openSearchService.getMovie("tt0106489");

        GetRequest request = requestCaptor.getValue().apply(new GetRequest.Builder()).build();
        assertThat(request.index()).isEqualTo(INDEX);
        assertThat(request.id()).isEqualTo("tt0106489");
    }

    @Test
    void getMovieReturnsEmptyWhenDocumentIsNotFound() throws IOException {
        when(openSearchClient.get(any(Function.class), eq(Movie.class)))
                .thenReturn(getResponse(false, null));

        Optional<Movie> result = openSearchService.getMovie("tt0106489");

        assertThat(result).isEmpty();
    }

    @Test
    void getMovieWrapsIOException() throws IOException {
        when(openSearchClient.get(any(Function.class), eq(Movie.class)))
                .thenThrow(new IOException("boom"));

        assertThatThrownBy(() -> openSearchService.getMovie("tt0106489"))
                .isInstanceOf(OpenSearchServiceException.class)
                .hasMessageContaining("tt0106489")
                .hasMessageContaining("boom")
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void getMovieWrapsOpenSearchException() throws IOException {
        OpenSearchException exception = mock(OpenSearchException.class);
        when(exception.getMessage()).thenReturn("boom");
        when(openSearchClient.get(any(Function.class), eq(Movie.class)))
                .thenThrow(exception);

        assertThatThrownBy(() -> openSearchService.getMovie("tt0106489"))
                .isInstanceOf(OpenSearchServiceException.class)
                .hasMessageContaining("tt0106489")
                .hasMessageContaining("boom")
                .hasCauseInstanceOf(OpenSearchException.class);
    }

    @Test
    void searchMoviesWithoutTitleUsesNoQueryAndConfiguredSort() throws IOException {
        ArgumentCaptor<Function<SearchRequest.Builder, ObjectBuilder<SearchRequest>>> requestCaptor =
                ArgumentCaptor.forClass(Function.class);
        when(openSearchClient.search(requestCaptor.capture(), eq(Movie.class)))
                .thenReturn(searchResponse(movie("tt0106489")));

        openSearchService.searchMovies(null);

        SearchRequest request = requestCaptor.getValue().apply(new SearchRequest.Builder()).build();
        assertThat(request.index()).containsExactly(INDEX);
        assertThat(request.size()).isEqualTo(50);
        assertThat(request.query()).isNull();
        assertThat(request.sort()).hasSize(1);
        assertThat(request.sort().getFirst().field().field()).isEqualTo("createdAt");
        assertThat(request.sort().getFirst().field().order()).isEqualTo(SortOrder.Asc);
    }

    @Test
    void searchMoviesWithBlankTitleUsesNoQuery() throws IOException {
        ArgumentCaptor<Function<SearchRequest.Builder, ObjectBuilder<SearchRequest>>> requestCaptor =
                ArgumentCaptor.forClass(Function.class);
        when(openSearchClient.search(requestCaptor.capture(), eq(Movie.class)))
                .thenReturn(searchResponse());

        openSearchService.searchMovies("   ");

        SearchRequest request = requestCaptor.getValue().apply(new SearchRequest.Builder()).build();
        assertThat(request.query()).isNull();
    }

    @Test
    void searchMoviesWithTitleUsesMatchQuery() throws IOException {
        ArgumentCaptor<Function<SearchRequest.Builder, ObjectBuilder<SearchRequest>>> requestCaptor =
                ArgumentCaptor.forClass(Function.class);
        when(openSearchClient.search(requestCaptor.capture(), eq(Movie.class)))
                .thenReturn(searchResponse());

        openSearchService.searchMovies("Matrix");

        SearchRequest request = requestCaptor.getValue().apply(new SearchRequest.Builder()).build();
        Query query = request.query();
        assertThat(query).isNotNull();
        assertThat(query.isMatch()).isTrue();
        assertThat(query.match().field()).isEqualTo("title");
        assertThat(query.match().query().stringValue()).isEqualTo("Matrix");
    }

    @Test
    void searchMoviesMapsHitsToMovieHits() throws IOException {
        Movie first = movie("tt0106489");
        Movie second = movie("tt0133093");
        when(openSearchClient.search(any(Function.class), eq(Movie.class)))
                .thenReturn(searchResponse(first, second));

        List<MovieHit> result = openSearchService.searchMovies(null);

        assertThat(result).hasSize(2);
        assertThat(result.getFirst().index()).isEqualTo(INDEX);
        assertThat(result.getFirst().id()).isEqualTo("tt0106489");
        assertThat(result.getFirst().score()).isEqualTo(1.0);
        assertThat(result.getFirst().source()).isSameAs(first);
        assertThat(result.get(1).id()).isEqualTo("tt0133093");
        assertThat(result.get(1).score()).isEqualTo(2.0);
        assertThat(result.get(1).source()).isSameAs(second);
    }

    @Test
    void searchMoviesWrapsIOException() throws IOException {
        when(openSearchClient.search(any(Function.class), eq(Movie.class)))
                .thenThrow(new IOException("boom"));

        assertThatThrownBy(() -> openSearchService.searchMovies("Matrix"))
                .isInstanceOf(OpenSearchServiceException.class)
                .hasMessageContaining("Matrix")
                .hasMessageContaining("boom")
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void saveMovieUsesNotAvailablePosterWhenMovieHasNoPoster() throws IOException {
        Movie movie = movie("tt0106489");
        when(posterService.getPosterNotAvailableUrl()).thenReturn(NOT_AVAILABLE_POSTER);
        when(openSearchClient.index(any(IndexRequest.class))).thenReturn(indexResponse());

        Movie saved = openSearchService.saveMovie(movie);

        assertThat(saved).isSameAs(movie);
        assertThat(saved.getPoster()).isEqualTo(NOT_AVAILABLE_POSTER);

        ArgumentCaptor<IndexRequest<Movie>> requestCaptor = ArgumentCaptor.forClass(IndexRequest.class);
        verify(openSearchClient).index(requestCaptor.capture());
        IndexRequest<Movie> request = requestCaptor.getValue();
        assertThat(request.index()).isEqualTo(INDEX);
        assertThat(request.id()).isEqualTo("tt0106489");
        assertThat(request.document()).isSameAs(movie);
        assertThat(request.refresh()).isEqualTo(Refresh.WaitFor);
        verify(posterService, never()).downloadFile(any(), any());
    }

    @Test
    void saveMovieKeepsExistingPoster() throws IOException {
        Movie movie = movie("tt0106489");
        movie.setPoster("http://localhost:4566/bucket/existing.jpg");
        when(posterService.getPosterNotAvailableUrl()).thenReturn(NOT_AVAILABLE_POSTER);
        when(openSearchClient.index(any(IndexRequest.class))).thenReturn(indexResponse());

        openSearchService.saveMovie(movie);

        assertThat(movie.getPoster()).isEqualTo("http://localhost:4566/bucket/existing.jpg");
        verify(posterService, never()).downloadFile(any(), any());
        verify(posterService, never()).uploadFile(any(File.class));
    }

    @Test
    void saveMovieDownloadsAndUploadsPosterUrl() throws IOException {
        Movie movie = movie("tt0106489");
        movie.setPosterUrl("https://example.com/poster.jpg");
        when(posterService.getPosterNotAvailableUrl()).thenReturn(NOT_AVAILABLE_POSTER);
        when(posterService.downloadFile(any(URL.class), eq("tt0106489")))
                .thenReturn(Optional.of("tmp/tt0106489.jpg"));
        when(posterService.uploadFile(any(File.class)))
                .thenReturn("http://localhost:4566/bucket/tt0106489.jpg");
        when(openSearchClient.index(any(IndexRequest.class))).thenReturn(indexResponse());

        openSearchService.saveMovie(movie);

        assertThat(movie.getPoster()).isEqualTo("http://localhost:4566/bucket/tt0106489.jpg");
        assertThat(movie.getPosterUrl()).isNull();
        verify(posterService).uploadFile(any(File.class));
    }

    @Test
    void saveMovieUsesNotAvailablePosterWhenPosterDownloadFails() throws IOException {
        Movie movie = movie("tt0106489");
        movie.setPosterUrl("https://example.com/poster.jpg");
        when(posterService.getPosterNotAvailableUrl()).thenReturn(NOT_AVAILABLE_POSTER);
        when(posterService.downloadFile(any(URL.class), eq("tt0106489")))
                .thenReturn(Optional.empty());
        when(openSearchClient.index(any(IndexRequest.class))).thenReturn(indexResponse());

        openSearchService.saveMovie(movie);

        assertThat(movie.getPoster()).isEqualTo(NOT_AVAILABLE_POSTER);
        assertThat(movie.getPosterUrl()).isNull();
        verify(posterService, never()).uploadFile(any(File.class));
    }

    @Test
    void saveMovieUsesNotAvailablePosterWhenPosterUrlIsInvalid() throws IOException {
        Movie movie = movie("tt0106489");
        movie.setPosterUrl("http://[invalid");
        when(posterService.getPosterNotAvailableUrl()).thenReturn(NOT_AVAILABLE_POSTER);
        when(openSearchClient.index(any(IndexRequest.class))).thenReturn(indexResponse());

        openSearchService.saveMovie(movie);

        assertThat(movie.getPoster()).isEqualTo(NOT_AVAILABLE_POSTER);
        verify(posterService, never()).downloadFile(any(), any());
    }

    @Test
    void saveMovieWrapsIOException() throws IOException {
        Movie movie = movie("tt0106489");
        when(posterService.getPosterNotAvailableUrl()).thenReturn(NOT_AVAILABLE_POSTER);
        when(openSearchClient.index(any(IndexRequest.class))).thenThrow(new IOException("boom"));

        assertThatThrownBy(() -> openSearchService.saveMovie(movie))
                .isInstanceOf(OpenSearchServiceException.class)
                .hasMessageContaining("tt0106489")
                .hasMessageContaining("boom")
                .hasCauseInstanceOf(IOException.class);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestConfig {

        @Bean
        AwsProperties awsProperties() {
            AwsProperties awsProperties = new AwsProperties();
            awsProperties.setEndpoint("http://localhost:4566");
            awsProperties.setRegion("eu-west-1");

            AwsProperties.OpenSearch openSearch = new AwsProperties.OpenSearch();
            openSearch.setDomain("my-domain");
            openSearch.setIndexes(INDEX);
            awsProperties.setOpensearch(openSearch);

            AwsProperties.S3 s3 = new AwsProperties.S3();
            s3.setBucketName("bucket");
            awsProperties.setS3(s3);
            return awsProperties;
        }
    }

    private Movie movie(String imdb) {
        Movie movie = new Movie();
        movie.setImdb(imdb);
        movie.setTitle("Title " + imdb);
        movie.setCreatedAt(1L);
        return movie;
    }

    private GetResponse<Movie> getResponse(boolean found, Movie movie) {
        return GetResponse.of(builder -> builder
                .index(INDEX)
                .id(movie != null ? movie.getImdb() : "missing")
                .found(found)
                .source(movie));
    }

    private SearchResponse<Movie> searchResponse(Movie... movies) {
        List<Hit<Movie>> hits = IntStream.range(0, movies.length)
                .mapToObj(i -> Hit.<Movie>of(builder -> builder
                        .index(INDEX)
                        .id(movies[i].getImdb())
                        .score(1.0 + i)
                        .source(movies[i])))
                .toList();
        return SearchResponse.searchResponseOf(builder -> builder
                .took(1)
                .timedOut(false)
                .shards(shards -> shards.total(1).successful(1).skipped(0).failed(0))
                .hits(hitsMetadata -> hitsMetadata
                        .total(total -> total.value(movies.length).relation(TotalHitsRelation.Eq))
                        .hits(hits)));
    }

    private IndexResponse indexResponse() {
        return mock(IndexResponse.class);
    }
}
