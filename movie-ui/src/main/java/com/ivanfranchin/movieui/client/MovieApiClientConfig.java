package com.ivanfranchin.movieui.client;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.HttpServiceGroup;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(
        group = "movie-api",
        types = MovieApiClient.class,
        clientType = HttpServiceGroup.ClientType.REST_CLIENT
)
public class MovieApiClientConfig {
}
