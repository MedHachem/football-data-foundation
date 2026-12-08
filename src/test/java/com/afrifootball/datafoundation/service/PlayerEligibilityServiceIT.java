package com.afrifootball.datafoundation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.afrifootball.datafoundation.AbstractIntegrationTest;
import com.afrifootball.datafoundation.dto.EligibilityResult;
import com.afrifootball.datafoundation.exception.NotFoundException;

class PlayerEligibilityServiceIT extends AbstractIntegrationTest {

    @Autowired
    private PlayerEligibilityService eligibilityService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void clubEligibilityIsTrueWithinASpellAndFalseOutsideIt() {
        var row = jdbc.queryForMap("""
                SELECT player_id, club_id, start_date, end_date FROM player_club_history
                WHERE start_date IS NOT NULL
                ORDER BY id LIMIT 1
                """);
        Long playerId = (Long) row.get("player_id");
        Long clubId = (Long) row.get("club_id");
        LocalDate start = ((java.sql.Date) row.get("start_date")).toLocalDate();

        EligibilityResult insideSpell = eligibilityService.checkClubEligibility(playerId, clubId, start);
        assertThat(insideSpell.eligible()).isTrue();

        EligibilityResult beforeAnyoneWasBorn = eligibilityService.checkClubEligibility(playerId, clubId, LocalDate.of(1800, 1, 1));
        assertThat(beforeAnyoneWasBorn.eligible()).isFalse();
        assertThat(beforeAnyoneWasBorn.reason()).isNotBlank();
    }

    @Test
    void competitionEligibilityMatchesParticipationRecord() {
        var row = jdbc.queryForMap("SELECT player_id, competition_season_id FROM player_competition_participation LIMIT 1");
        Long playerId = (Long) row.get("player_id");
        Long competitionSeasonId = (Long) row.get("competition_season_id");

        assertThat(eligibilityService.checkCompetitionEligibility(playerId, competitionSeasonId).eligible()).isTrue();
        assertThat(eligibilityService.checkCompetitionEligibility(playerId, -1L).eligible()).isFalse();
    }

    @Test
    void nationalityEligibilityCoversPrimaryAndSecondaryNationality() {
        Long dualNationalPlayerId = jdbc.queryForObject(
                "SELECT id FROM player WHERE secondary_nationality_country_id IS NOT NULL LIMIT 1", Long.class);
        Long primaryCountryId = jdbc.queryForObject(
                "SELECT nationality_country_id FROM player WHERE id = ?", Long.class, dualNationalPlayerId);
        Long secondaryCountryId = jdbc.queryForObject(
                "SELECT secondary_nationality_country_id FROM player WHERE id = ?", Long.class, dualNationalPlayerId);
        Long unrelatedCountryId = jdbc.queryForObject(
                "SELECT id FROM country WHERE id <> ? AND id <> ? LIMIT 1", Long.class, primaryCountryId, secondaryCountryId);

        assertThat(eligibilityService.checkNationalityEligibility(dualNationalPlayerId, primaryCountryId).eligible()).isTrue();
        assertThat(eligibilityService.checkNationalityEligibility(dualNationalPlayerId, secondaryCountryId).eligible()).isTrue();
        assertThat(eligibilityService.checkNationalityEligibility(dualNationalPlayerId, unrelatedCountryId).eligible()).isFalse();
    }

    @Test
    void nationalityEligibilityThrowsForUnknownPlayer() {
        assertThatThrownBy(() -> eligibilityService.checkNationalityEligibility(-1L, 1L))
                .isInstanceOf(NotFoundException.class);
    }
}
