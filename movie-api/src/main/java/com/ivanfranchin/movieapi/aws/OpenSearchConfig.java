package com.ivanfranchin.movieapi.aws;

import lombok.RequiredArgsConstructor;
import org.apache.hc.core5.http.HttpHost;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.transport.OpenSearchTransport;
import org.opensearch.client.transport.httpclient5.ApacheHttpClient5TransportBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.URISyntaxException;

@RequiredArgsConstructor
@Configuration
public class OpenSearchConfig {

    private final AwsProperties awsProperties;

    @Bean
    OpenSearchClient openSearchClient() throws URISyntaxException {
        OpenSearchTransport transport = ApacheHttpClient5TransportBuilder
                .builder(HttpHost.create(awsProperties.getEndpoint()))
                .setPathPrefix(String.format("/opensearch/%s/%s",
                        awsProperties.getRegion(), awsProperties.getOpensearch().getDomain()))
                .build();
        return new OpenSearchClient(transport);
    }
}
