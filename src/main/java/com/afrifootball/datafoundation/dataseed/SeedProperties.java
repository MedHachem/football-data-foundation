package com.afrifootball.datafoundation.dataseed;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Binds {@code app.seed.mock-data.*}. {@code enabled} defaults to false and is only ever
 * flipped on in {@code application-dev.yml} - combined with {@link DevDataSeeder} being
 * {@code @Profile("dev")}-gated, loading the mock dataset requires both the dev profile
 * AND this flag, so a single misconfiguration can't accidentally seed mock data.
 */
@ConfigurationProperties(prefix = "app.seed.mock-data")
public class SeedProperties {

    private boolean enabled = false;
    private String location = "classpath:seed/dev";
    private boolean forceReseed = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public boolean isForceReseed() {
        return forceReseed;
    }

    public void setForceReseed(boolean forceReseed) {
        this.forceReseed = forceReseed;
    }
}
