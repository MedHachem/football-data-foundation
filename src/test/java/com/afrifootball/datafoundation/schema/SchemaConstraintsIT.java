package com.afrifootball.datafoundation.schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Savepoint;
import java.sql.Statement;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Exercises the raw SQL constraints Flyway creates (V1-V20) directly against a real
 * Postgres - no Spring context, since these are database-level guarantees that must hold
 * regardless of which application (or a future second application) writes through them.
 *
 * <p>Each test runs inside its own transaction that's rolled back afterward (see
 * {@link #rollbackPreviousTest()}), so fixture rows from one test don't leak into another.
 * Statements expected to fail use {@link #execExpectingFailure} rather than letting the
 * exception propagate, because a failed statement aborts the rest of the Postgres
 * transaction - without rolling back to a savepoint, every subsequent statement in the same
 * test would also fail, regardless of what it does.
 */
@Testcontainers
class SchemaConstraintsIT {

    private static PostgreSQLContainer<?> postgres;
    private static Connection connection;

    @BeforeAll
    static void migrateSchema() throws SQLException {
        postgres = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"));
        postgres.start();

        Flyway.configure()
                .dataSource(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        connection = DriverManager.getConnection(postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        connection.setAutoCommit(false);
    }

    @AfterAll
    static void tearDown() throws SQLException {
        connection.close();
        postgres.stop();
    }

    @BeforeEach
    void rollbackPreviousTest() throws SQLException {
        connection.rollback();
    }

    private long mockSourceId() throws SQLException {
        return singleLong("SELECT id FROM data_source WHERE name = 'Synthetic Mock Data Generator'");
    }

    private long nigeriaCountryId() throws SQLException {
        return singleLong("SELECT id FROM country WHERE iso3_code = 'NGA'");
    }

    private long singleLong(String sql) throws SQLException {
        try (Statement st = connection.createStatement(); var rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private void exec(String sql) throws SQLException {
        try (Statement st = connection.createStatement()) {
            st.execute(sql);
        }
    }

    /** Runs a statement expected to violate a constraint, asserts the constraint name appears in the error, and recovers the transaction via a savepoint rollback so the test can continue issuing statements. */
    private void execExpectingFailure(String sql, String expectedConstraintName) throws SQLException {
        Savepoint savepoint = connection.setSavepoint();
        try (Statement st = connection.createStatement()) {
            st.execute(sql);
            fail("Expected statement to violate constraint '" + expectedConstraintName + "' but it succeeded: " + sql);
        } catch (SQLException e) {
            assertThat(e.getMessage()).contains(expectedConstraintName);
        } finally {
            connection.rollback(savepoint);
        }
    }

    @Test
    void referenceDataIsPresentFromFlyway() throws SQLException {
        assertThat(singleLong("SELECT count(*) FROM country")).isEqualTo(10);
        assertThat(singleLong("SELECT count(*) FROM player_position")).isEqualTo(15);
        assertThat(singleLong("SELECT count(*) FROM data_source")).isEqualTo(6);
    }

    @Test
    void countryIso3CodeMustBeUnique() throws SQLException {
        execExpectingFailure(
                "INSERT INTO country (iso3_code, iso2_code, name) VALUES ('NGA', 'ZZ', 'Duplicate Nigeria')",
                "uq_country_iso3");
    }

    @Test
    void playerClubHistoryRejectsOverlappingNonLoanSpells() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        exec("INSERT INTO club (name, country_id, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('Test Club A', " + countryId + ", " + sourceId + ", true, 'MOCK')");
        exec("INSERT INTO club (name, country_id, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('Test Club B', " + countryId + ", " + sourceId + ", true, 'MOCK')");
        exec("INSERT INTO player (first_name, last_name, display_name, nationality_country_id, data_source_id, "
                + "is_synthetic, verification_status) VALUES ('Test', 'Player', 'Test Player', " + countryId + ", "
                + sourceId + ", true, 'MOCK')");

        exec("""
                INSERT INTO player_club_history (player_id, club_id, start_date, end_date, transfer_type,
                                                   data_source_id, is_synthetic, verification_status)
                SELECT p.id, c.id, '2022-01-01', '2023-01-01', 'TRANSFER', %d, true, 'MOCK'
                FROM player p, club c WHERE p.display_name = 'Test Player' AND c.name = 'Test Club A'
                """.formatted(sourceId));

        execExpectingFailure("""
                INSERT INTO player_club_history (player_id, club_id, start_date, end_date, transfer_type,
                                                   data_source_id, is_synthetic, verification_status)
                SELECT p.id, c.id, '2022-06-01', '2023-06-01', 'TRANSFER', %d, true, 'MOCK'
                FROM player p, club c WHERE p.display_name = 'Test Player' AND c.name = 'Test Club B'
                """.formatted(sourceId), "excl_pch_no_overlapping_spells");
    }

    @Test
    void playerClubHistoryAllowsOverlappingLoanSpell() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        exec("INSERT INTO club (name, country_id, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('Parent Club', " + countryId + ", " + sourceId + ", true, 'MOCK')");
        exec("INSERT INTO club (name, country_id, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('Loan Club', " + countryId + ", " + sourceId + ", true, 'MOCK')");
        exec("INSERT INTO player (first_name, last_name, display_name, nationality_country_id, data_source_id, "
                + "is_synthetic, verification_status) VALUES ('Loan', 'Player', 'Loan Player', " + countryId + ", "
                + sourceId + ", true, 'MOCK')");

        exec("""
                INSERT INTO player_club_history (player_id, club_id, start_date, end_date, transfer_type,
                                                   data_source_id, is_synthetic, verification_status)
                SELECT p.id, c.id, '2022-01-01', '2023-01-01', 'TRANSFER', %d, true, 'MOCK'
                FROM player p, club c WHERE p.display_name = 'Loan Player' AND c.name = 'Parent Club'
                """.formatted(sourceId));

        // Should NOT throw: LOAN is excluded from the overlap rule.
        exec("""
                INSERT INTO player_club_history (player_id, club_id, start_date, end_date, transfer_type,
                                                   data_source_id, is_synthetic, verification_status)
                SELECT p.id, c.id, '2022-06-01', '2022-12-01', 'LOAN', %d, true, 'MOCK'
                FROM player p, club c WHERE p.display_name = 'Loan Player' AND c.name = 'Loan Club'
                """.formatted(sourceId));

        assertThat(singleLong("SELECT count(*) FROM player_club_history h JOIN player p ON p.id = h.player_id "
                + "WHERE p.display_name = 'Loan Player'")).isEqualTo(2);
    }

    @Test
    void participationRejectsBothClubAndCountrySet() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        setUpOneEdition(sourceId, countryId);

        execExpectingFailure("""
                INSERT INTO player_competition_participation (player_id, competition_season_id, club_id, country_id,
                                                                 data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, c.id, co.id, %d, true, 'MOCK'
                FROM player p, competition_season cs, club c, country co
                WHERE p.display_name = 'Edition Player' AND c.name = 'Edition Club' AND co.iso3_code = 'NGA'
                """.formatted(sourceId), "ck_pcp_exactly_one_side");
    }

    @Test
    void participationRejectsNeitherClubNorCountrySet() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        setUpOneEdition(sourceId, countryId);

        execExpectingFailure("""
                INSERT INTO player_competition_participation (player_id, competition_season_id,
                                                                 data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, %d, true, 'MOCK'
                FROM player p, competition_season cs
                WHERE p.display_name = 'Edition Player'
                """.formatted(sourceId), "ck_pcp_exactly_one_side");
    }

    @Test
    void duplicateClubSideParticipationIsRejectedButCountrySideIsIndependentlyAllowed() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        setUpOneEdition(sourceId, countryId);

        exec("""
                INSERT INTO player_competition_participation (player_id, competition_season_id, club_id,
                                                                 data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, c.id, %d, true, 'MOCK'
                FROM player p, competition_season cs, club c
                WHERE p.display_name = 'Edition Player' AND c.name = 'Edition Club'
                """.formatted(sourceId));

        execExpectingFailure("""
                INSERT INTO player_competition_participation (player_id, competition_season_id, club_id,
                                                                 data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, c.id, %d, true, 'MOCK'
                FROM player p, competition_season cs, club c
                WHERE p.display_name = 'Edition Player' AND c.name = 'Edition Club'
                """.formatted(sourceId), "uq_pcp_player_edition_club");

        // A country-side row for the SAME player/edition uses a different partial unique index, so it's allowed -
        // this only works because execExpectingFailure recovered the transaction via a savepoint rollback above.
        exec("""
                INSERT INTO player_competition_participation (player_id, competition_season_id, country_id,
                                                                 data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, co.id, %d, true, 'MOCK'
                FROM player p, competition_season cs, country co
                WHERE p.display_name = 'Edition Player' AND co.iso3_code = 'NGA'
                """.formatted(sourceId));

        assertThat(singleLong("SELECT count(*) FROM player_competition_participation pcp "
                + "JOIN player p ON p.id = pcp.player_id WHERE p.display_name = 'Edition Player'")).isEqualTo(2);
    }

    @Test
    void trophyRejectsTeamCompetitionWithoutClubOrCountry() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        setUpOneEdition(sourceId, countryId);

        execExpectingFailure("""
                INSERT INTO player_trophy (player_id, competition_season_id, trophy_type,
                                             data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, 'TEAM_COMPETITION', %d, true, 'MOCK'
                FROM player p, competition_season cs WHERE p.display_name = 'Edition Player'
                """.formatted(sourceId), "ck_trophy_team_requires_club_or_country");
    }

    @Test
    void trophyRejectsIndividualAwardWithoutAwardName() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        setUpOneEdition(sourceId, countryId);

        execExpectingFailure("""
                INSERT INTO player_trophy (player_id, competition_season_id, trophy_type,
                                             data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, 'INDIVIDUAL_AWARD', %d, true, 'MOCK'
                FROM player p, competition_season cs WHERE p.display_name = 'Edition Player'
                """.formatted(sourceId), "ck_trophy_individual_requires_name");
    }

    @Test
    void trophyRejectsBothClubAndCountrySet() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();
        setUpOneEdition(sourceId, countryId);

        execExpectingFailure("""
                INSERT INTO player_trophy (player_id, competition_season_id, trophy_type, club_id, country_id,
                                             data_source_id, is_synthetic, verification_status)
                SELECT p.id, cs.id, 'TEAM_COMPETITION', c.id, co.id, %d, true, 'MOCK'
                FROM player p, competition_season cs, club c, country co
                WHERE p.display_name = 'Edition Player' AND c.name = 'Edition Club' AND co.iso3_code = 'NGA'
                """.formatted(sourceId), "ck_trophy_not_both_club_and_country");
    }

    @Test
    void verificationStatusCheckConstraintRejectsInvalidValue() throws SQLException {
        long sourceId = mockSourceId();
        long countryId = nigeriaCountryId();

        execExpectingFailure("""
                INSERT INTO player (first_name, last_name, display_name, nationality_country_id, data_source_id,
                                     is_synthetic, verification_status)
                VALUES ('Bad', 'Status', 'Bad Status', %d, %d, true, 'NOT_A_REAL_STATUS')
                """.formatted(countryId, sourceId), "ck_player_verification_status");
    }

    private void setUpOneEdition(long sourceId, long countryId) throws SQLException {
        exec("INSERT INTO club (name, country_id, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('Edition Club', " + countryId + ", " + sourceId + ", true, 'MOCK')");
        exec("INSERT INTO competition (name, type, country_id, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('Edition League', 'LEAGUE', " + countryId + ", " + sourceId + ", true, 'MOCK')");
        exec("INSERT INTO season (name, start_date, end_date, data_source_id, is_synthetic, verification_status) "
                + "VALUES ('2099/2100', '2099-08-01', '2100-06-30', " + sourceId + ", true, 'MOCK')");
        exec("""
                INSERT INTO competition_season (competition_id, season_id, data_source_id, is_synthetic, verification_status)
                SELECT c.id, s.id, %d, true, 'MOCK'
                FROM competition c, season s WHERE c.name = 'Edition League' AND s.name = '2099/2100'
                """.formatted(sourceId));
        exec("INSERT INTO player (first_name, last_name, display_name, nationality_country_id, data_source_id, "
                + "is_synthetic, verification_status) VALUES ('Edition', 'Player', 'Edition Player', " + countryId
                + ", " + sourceId + ", true, 'MOCK')");
    }
}
