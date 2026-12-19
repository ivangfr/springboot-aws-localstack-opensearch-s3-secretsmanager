package com.ivanfranchin.movieapi.omdb;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.service.registry.HttpServiceGroup;
import org.springframework.web.service.registry.ImportHttpServices;

@Configuration
@ImportHttpServices(
        group = "omdbapi",
        types = OmdbApiClient.class,
        clientType = HttpServiceGroup.ClientType.REST_CLIENT
)
public class OmdbApiClientConfig {
}
