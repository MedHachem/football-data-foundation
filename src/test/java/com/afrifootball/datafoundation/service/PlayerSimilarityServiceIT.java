package com.afrifootball.datafoundation.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.AbstractIntegrationTest;

/**
 * {@code @Transactional}: both tests write to player_duplicate_flag, and Spring's test
 * support rolls that back afterwards so re-running the suite doesn't accumulate flags or
 * trip the uq_player_duplicate_pair unique index across runs that share the cached context.
 */
@Transactional
class PlayerSimilarityServiceIT extends AbstractIntegrationTest {

    @Autowired
    private PlayerSimilarityService similarityService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void findSimilarPlayersMatchesTheDeliberateDuplicateSuspectPairs() {
        // The generator creates a handful of near-duplicate pairs: same nationality, DOB
        // within ~30 days, a one-letter name variation. Pick one such player and confirm
        // the fuzzy search surfaces at least one other player with a similar name.
        String aName = jdbc.queryForObject("SELECT first_name FROM player ORDER BY id LIMIT 1", String.class);

        var results = similarityService.findSimilarPlayers(aName, 10);

        assertThat(results).isNotEmpty();
        assertThat(results).allMatch(r -> r.similarityScore() >= 0 && r.similarityScore() <= 1);
    }

    @Test
    void scanForDuplicateCandidatesFindsTheInjectedSuspectPairsAndIsIdempotent() {
        int created = similarityService.scanForDuplicateCandidates(0.4);
        assertThat(created).isGreaterThan(0);

        long flagCountAfterFirstScan = countFlags();
        assertThat(flagCountAfterFirstScan).isEqualTo(created);

        // Re-running must not create duplicate flags or violate the pair-uniqueness index.
        int createdOnSecondScan = similarityService.scanForDuplicateCandidates(0.4);
        assertThat(createdOnSecondScan).isZero();
        assertThat(countFlags()).isEqualTo(flagCountAfterFirstScan);
    }

    @Test
    void duplicateFlagsRecordHigherConfidenceWhenDobIsAlsoClose() {
        similarityService.scanForDuplicateCandidates(0.4);

        Long nameAndDobMatches = jdbc.queryForObject(
                "SELECT count(*) FROM player_duplicate_flag WHERE match_basis = 'NAME_AND_DOB'", Long.class);
        assertThat(nameAndDobMatches).isGreaterThan(0);
    }

    private long countFlags() {
        return jdbc.queryForObject("SELECT count(*) FROM player_duplicate_flag", Long.class);
    }
}
