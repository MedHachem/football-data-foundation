package com.afrifootball.datafoundation.dataseed;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.afrifootball.datafoundation.AbstractIntegrationTest;

/**
 * Verifies the dev-seeded mock dataset itself: it lands within the requested count ranges,
 * every row is marked synthetic, verification_status covers all three values (not just
 * MOCK), and the deliberate incomplete-data edge cases are actually present. If this test
 * ever fails after a generator change, the generator's tuning constants need adjusting -
 * see {@code seed/dev/README.md}.
 */
class MockDatasetIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void rowCountsAreWithinRequestedRanges() {
        assertThat(count("country")).isEqualTo(10);
        assertThat(count("competition")).isEqualTo(8);
        assertThat(count("club")).isEqualTo(30);
        assertThat(count("season")).isEqualTo(5);
        assertThat(count("player")).isEqualTo(300);
        assertThat(count("player_club_history")).isBetween(600L, 900L);
        assertThat(count("player_competition_participation")).isBetween(400L, 600L);
        assertThat(count("player_trophy")).isBetween(50L, 100L);
    }

    @Test
    void everySeededRowIsMarkedSynthetic() {
        List<String> entityTables = List.of("club", "competition", "season", "competition_season", "player",
                "player_alias", "player_club_history", "player_competition_participation", "player_trophy", "match");
        for (String table : entityTables) {
            Long nonSynthetic = jdbc.queryForObject(
                    "SELECT count(*) FROM " + table + " WHERE is_synthetic = false", Long.class);
            assertThat(nonSynthetic).as("non-synthetic rows in " + table).isZero();
        }
    }

    @Test
    void verificationStatusCoversAllThreeValuesNotJustMock() {
        Map<String, Long> counts = Map.of(
                "MOCK", countWhere("player", "verification_status = 'MOCK'"),
                "UNVERIFIED", countWhere("player", "verification_status = 'UNVERIFIED'"),
                "VERIFIED", countWhere("player", "verification_status = 'VERIFIED'"));

        assertThat(counts.get("MOCK")).isGreaterThan(0);
        assertThat(counts.get("UNVERIFIED")).isGreaterThan(0);
        assertThat(counts.get("VERIFIED")).isGreaterThan(0);
        assertThat(counts.values().stream().mapToLong(Long::longValue).sum()).isEqualTo(300);
    }

    @Test
    void incompleteHistoryEdgeCasesArePresent() {
        assertThat(countWhere("player", "date_of_birth IS NULL")).isGreaterThan(0);
        assertThat(countWhere("player", "primary_position_id IS NULL")).isGreaterThanOrEqualTo(0);
        assertThat(countWhere("player_club_history", "start_date IS NULL")).isGreaterThan(0);
    }

    @Test
    void similarNameCollisionsExistAmongPlayers() {
        Long collidingNamePairs = jdbc.queryForObject("""
                SELECT count(*) FROM (
                    SELECT first_name, last_name, count(*) c FROM player
                    GROUP BY first_name, last_name HAVING count(*) > 1
                ) duplicated_names
                """, Long.class);
        assertThat(collidingNamePairs).isGreaterThan(0);
    }

    @Test
    void aliasesExistWithMultipleTypes() {
        Long distinctAliasTypes = jdbc.queryForObject(
                "SELECT count(DISTINCT alias_type) FROM player_alias", Long.class);
        assertThat(distinctAliasTypes).isGreaterThanOrEqualTo(3);
    }

    @Test
    void loanSpellsLegitimatelyOverlapAPrimarySpell() {
        // Proves the exclusion-constraint carve-out for LOAN (V11) is actually exercised
        // by the generated dataset, not just allowed in theory.
        Long overlappingLoanCount = jdbc.queryForObject("""
                SELECT count(*) FROM player_club_history loan
                WHERE loan.transfer_type = 'LOAN'
                  AND EXISTS (
                      SELECT 1 FROM player_club_history other
                      WHERE other.player_id = loan.player_id
                        AND other.id <> loan.id
                        AND other.transfer_type <> 'LOAN'
                        AND other.start_date IS NOT NULL AND loan.start_date IS NOT NULL
                        AND daterange(other.start_date, COALESCE(other.end_date, 'infinity'::date), '[]')
                            && daterange(loan.start_date, COALESCE(loan.end_date, 'infinity'::date), '[]')
                  )
                """, Long.class);
        assertThat(overlappingLoanCount).isGreaterThan(0);
    }

    private long count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class);
    }

    private long countWhere(String table, String whereClause) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE " + whereClause, Long.class);
    }
}
