package com.afrifootball.datafoundation.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS for the public API: any origin may issue GET requests under {@code /api/v1/**} (every
 * read endpoint), plus POST specifically for Football Bingo's one write endpoint
 * ({@code POST /bingo/sessions/{id}/answers} - see the README's "Security model" for why that
 * single write is still served with no authentication). No cookies/credentials are involved
 * anywhere in this app, so {@code allowCredentials} is deliberately left false - combining it
 * with a wildcard origin is both invalid and unnecessary here.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/v1/**")
                .allowedMethods("GET", "POST")
                .allowedOrigins("*");
    }
}
