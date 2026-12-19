package com.ivanfranchin.movieapi.aws;

import lombok.RequiredArgsConstructor;
import org.apache.hc.core5.http.HttpHost;
import org.opensearch.client.opensearch.CloseableOpenSearchClient;
import org.opensearch.client.transport.OpenSearchTransport;
import org.opensearch.client.transport.httpclient5.ApacheHttpClient5TransportBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URISyntaxException;

@RequiredArgsConstructor
@Configuration
public class OpenSearchConfig {

    private final AwsProperties awsProperties;

    @Bean(destroyMethod = "close")
    CloseableOpenSearchClient openSearchClient() {
        OpenSearchTransport transport = ApacheHttpClient5TransportBuilder
                .builder(createHttpHost(awsProperties.getEndpoint()))
                .setPathPrefix(String.format("/opensearch/%s/%s",
                        awsProperties.getRegion(), awsProperties.getOpensearch().getDomain()))
                .build();
        return new CloseableOpenSearchClient(transport);
    }

    private HttpHost createHttpHost(String endpoint) {
        try {
            return HttpHost.create(endpoint);
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Invalid AWS endpoint URI: " + endpoint, e);
        }
    }
}
