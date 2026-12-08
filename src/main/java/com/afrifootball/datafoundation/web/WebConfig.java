package com.afrifootball.datafoundation.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS for the public, read-only API: any origin may issue GET requests under
 * {@code /api/v1/**} (no cookies/credentials are involved anywhere in this app, so
 * {@code allowCredentials} is deliberately left false - combining it with a wildcard
 * origin is both invalid and unnecessary here).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/v1/**")
                .allowedMethods("GET")
                .allowedOrigins("*");
    }
}
