package com.afrifootball.datafoundation.web;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

class CompetitionControllerIT extends AbstractWebIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void listReturnsAllEightCompetitions() throws Exception {
        mockMvc.perform(get("/api/v1/competitions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(8)));
    }

    @Test
    void detailReturns200ForExistingCompetition() throws Exception {
        Long id = jdbc.queryForObject("SELECT id FROM competition LIMIT 1", Long.class);

        mockMvc.perform(get("/api/v1/competitions/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").exists());
    }

    @Test
    void detailReturns404ForMissingCompetition() throws Exception {
        mockMvc.perform(get("/api/v1/competitions/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void afconHasFewerSeasonsThanADomesticLeague() throws Exception {
        Long afconId = jdbc.queryForObject("SELECT id FROM competition WHERE name = 'Africa Cup of Nations'", Long.class);
        Long leagueId = jdbc.queryForObject("SELECT id FROM competition WHERE name = 'Egyptian Premier League'", Long.class);

        mockMvc.perform(get("/api/v1/competitions/" + afconId + "/seasons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(get("/api/v1/competitions/" + leagueId + "/seasons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));
    }

    @Test
    void participantsEndpointReturnsPlayersForAKnownEdition() throws Exception {
        var row = jdbc.queryForMap("""
                SELECT cs.competition_id AS competition_id, cs.season_id AS season_id
                FROM competition_season cs
                JOIN player_competition_participation p ON p.competition_season_id = cs.id
                GROUP BY cs.competition_id, cs.season_id
                HAVING count(*) >= 1 LIMIT 1
                """);
        Long competitionId = (Long) row.get("competition_id");
        Long seasonId = (Long) row.get("season_id");

        mockMvc.perform(get("/api/v1/competitions/" + competitionId + "/seasons/" + seasonId + "/participants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void participantsEndpointReturns404ForUnknownEdition() throws Exception {
        Long competitionId = jdbc.queryForObject("SELECT id FROM competition LIMIT 1", Long.class);

        mockMvc.perform(get("/api/v1/competitions/" + competitionId + "/seasons/999999999/participants"))
                .andExpect(status().isNotFound());
    }

    @Test
    void negativeIdIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/competitions/-1")).andExpect(status().isBadRequest());
    }
}
