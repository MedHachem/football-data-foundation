package com.afrifootball.datafoundation.dataseed;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Second, independent layer of defence against mock data reaching production (the first
 * being that {@link DevDataSeeder} only ever runs under the {@code dev} profile).
 *
 * <p>This runs only under {@code prod} and refuses to let the application start if any
 * entity table contains an {@code is_synthetic = true} row - the scenario this guards
 * against is a dev database snapshot or backup being restored into a production
 * environment by mistake, which would otherwise serve fictional player data to real users
 * without any other signal that something is wrong.
 */
@Component
@Profile("prod")
class ProdSyntheticDataGuard implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ProdSyntheticDataGuard.class);

    // Fixed, compile-time list - never derived from external input - so building SQL by
    // concatenation here does not introduce a SQL injection risk.
    private static final List<String> SYNTHETIC_CHECKED_TABLES = List.of(
            "club", "competition", "season", "competition_season", "player", "player_alias",
            "player_club_history", "player_competition_participation", "player_trophy", "match",
            "player_match_appearance"
    );

    private final JdbcTemplate jdbc;

    ProdSyntheticDataGuard(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String table : SYNTHETIC_CHECKED_TABLES) {
            Long count = jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE is_synthetic = true", Long.class);
            if (count != null && count > 0) {
                throw new IllegalStateException(
                        "Refusing to start under the 'prod' profile: table '" + table + "' contains " + count
                        + " synthetic (is_synthetic=true) row(s). This usually means a dev database snapshot was "
                        + "restored into a production environment by mistake. Remove the synthetic rows before "
                        + "starting this application with the 'prod' profile.");
            }
        }
        log.info("Production synthetic-data guard passed: no is_synthetic=true rows found.");
    }
}
