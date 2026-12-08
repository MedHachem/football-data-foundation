package com.afrifootball.datafoundation;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Base class for tests that need the full Spring context against a real, migrated and
 * dev-seeded Postgres database. The {@code dev} profile is active so {@code DevDataSeeder}
 * loads the mock dataset on context startup - subsequent tests query the same data rather
 * than each re-seeding it.
 *
 * <p>Tests that mutate data should be annotated {@code @Transactional} so Spring's test
 * support rolls the change back, keeping the shared dataset clean for other test classes
 * that reuse the same cached context.
 */
@SpringBootTest
@ActiveProfiles("dev")
public abstract class AbstractIntegrationTest {

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.CONTAINER::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.CONTAINER::getPassword);
    }
}
