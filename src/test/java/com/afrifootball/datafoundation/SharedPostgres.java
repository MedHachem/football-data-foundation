package com.afrifootball.datafoundation;

import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * One Postgres container, started once per test JVM and reused by every integration test
 * class via {@link AbstractIntegrationTest}. Maven Surefire runs all tests of this module
 * in a single forked JVM by default, so this static field is initialized exactly once -
 * combined with Spring's test context caching (every subclass uses identical
 * {@code @SpringBootTest}/profile/dynamic-property configuration), the whole suite shares
 * one Postgres instance and one Spring context instead of paying migration+seed cost per
 * test class.
 */
final class SharedPostgres {

    static final PostgreSQLContainer<?> CONTAINER =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));

    static {
        CONTAINER.start();
    }

    private SharedPostgres() {
    }
}
