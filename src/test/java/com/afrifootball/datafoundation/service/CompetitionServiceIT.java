package com.afrifootball.datafoundation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.afrifootball.datafoundation.AbstractIntegrationTest;
import com.afrifootball.datafoundation.dto.CompetitionRefDto;
import com.afrifootball.datafoundation.dto.CompetitionSeasonDto;
import com.afrifootball.datafoundation.dto.PlayerSummaryDto;
import com.afrifootball.datafoundation.exception.NotFoundException;

class CompetitionServiceIT extends AbstractIntegrationTest {

    @Autowired
    private CompetitionService competitionService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void listsAllEightCompetitions() {
        List<CompetitionRefDto> competitions = competitionService.listCompetitions();
        assertThat(competitions).hasSize(8);
    }

    @Test
    void afconHasFewerEditionsThanADomesticLeagueBecauseItDoesNotRunEverySeason() {
        Long afconId = jdbc.queryForObject("SELECT id FROM competition WHERE name = 'Africa Cup of Nations'", Long.class);
        Long leagueId = jdbc.queryForObject("SELECT id FROM competition WHERE name = 'Egyptian Premier League'", Long.class);

        List<CompetitionSeasonDto> afconEditions = competitionService.listEditions(afconId);
        List<CompetitionSeasonDto> leagueEditions = competitionService.listEditions(leagueId);

        assertThat(afconEditions).hasSize(2);
        assertThat(leagueEditions).hasSize(5);
        // Ordered by season start date ascending.
        for (int i = 1; i < leagueEditions.size(); i++) {
            assertThat(leagueEditions.get(i).startDate()).isAfter(leagueEditions.get(i - 1).startDate());
        }
    }

    @Test
    void getEditionThrowsForANonExistentCombination() {
        Long competitionId = jdbc.queryForObject("SELECT id FROM competition LIMIT 1", Long.class);
        assertThatThrownBy(() -> competitionService.getEdition(competitionId, -1L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void listParticipantsReturnsDistinctPlayersForAnEdition() {
        Long competitionSeasonId = jdbc.queryForObject("""
                SELECT competition_season_id FROM player_competition_participation
                GROUP BY competition_season_id HAVING count(*) >= 2 LIMIT 1
                """, Long.class);
        Long expectedDistinctPlayers = jdbc.queryForObject(
                "SELECT count(DISTINCT player_id) FROM player_competition_participation WHERE competition_season_id = ?",
                Long.class, competitionSeasonId);

        List<PlayerSummaryDto> participants = competitionService.listParticipants(competitionSeasonId);

        assertThat(participants).hasSize(expectedDistinctPlayers.intValue());
    }

    @Test
    void listClubTrophiesReturnsOnlyThatClubsTrophies() {
        Long clubId = jdbc.queryForObject(
                "SELECT club_id FROM player_trophy WHERE club_id IS NOT NULL GROUP BY club_id LIMIT 1", Long.class);
        String clubName = jdbc.queryForObject("SELECT name FROM club WHERE id = ?", String.class, clubId);

        var trophies = competitionService.listClubTrophies(clubId);

        assertThat(trophies).isNotEmpty().allMatch(t -> clubName.equals(t.teamName()));
    }
}
