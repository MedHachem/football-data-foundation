package com.afrifootball.datafoundation.web;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import com.afrifootball.datafoundation.AbstractIntegrationTest;

/**
 * Base for controller tests: same dev-seeded Postgres context as {@link AbstractIntegrationTest},
 * plus a {@code MockMvc} bean for exercising the real DispatcherServlet pipeline (routing,
 * validation, JSON (de)serialization, the exception handler) without a bound port.
 *
 * <p>{@code @AutoConfigureMockMvc} changes the cached application context's configuration,
 * so these tests share one context among themselves and the plain service IT classes share
 * a separate one - two cached contexts total for the suite, not one per test class.
 */
@AutoConfigureMockMvc
public abstract class AbstractWebIntegrationTest extends AbstractIntegrationTest {
}
