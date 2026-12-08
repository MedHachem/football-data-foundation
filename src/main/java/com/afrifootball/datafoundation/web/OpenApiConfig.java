package com.afrifootball.datafoundation.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI footballDataFoundationOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Football Data Foundation API")
                .version("v1")
                .description("""
                        Read-only reference-data API (countries, players, clubs, competitions, seasons,
                        career history, trophies) for the African football gaming platform. No game logic
                        lives here. In the dev profile this is served over a synthetic mock dataset - see
                        verificationStatus and synthetic fields on every response for provenance.
                        """)
                .contact(new Contact().name("football-data-foundation")));
    }
}
