package com.afrifootball.datafoundation.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

class EligibilityControllerIT extends AbstractWebIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void clubEligibilityIsTrueInsideASpellAndFalseOutsideIt() throws Exception {
        var row = jdbc.queryForMap("""
                SELECT player_id, club_id, start_date FROM player_club_history
                WHERE start_date IS NOT NULL ORDER BY id LIMIT 1
                """);
        Long playerId = (Long) row.get("player_id");
        Long clubId = (Long) row.get("club_id");
        String startDate = row.get("start_date").toString();

        mockMvc.perform(get("/api/v1/players/" + playerId + "/eligibility/club")
                        .param("clubId", clubId.toString())
                        .param("onDate", startDate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true));

        mockMvc.perform(get("/api/v1/players/" + playerId + "/eligibility/club")
                        .param("clubId", clubId.toString())
                        .param("onDate", "1800-01-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(false));
    }

    @Test
    void clubEligibilityMissingOnDateIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players/1/eligibility/club").param("clubId", "1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Missing required parameter: onDate"));
    }

    @Test
    void clubEligibilityMalformedDateIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players/1/eligibility/club")
                        .param("clubId", "1")
                        .param("onDate", "not-a-date"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void competitionEligibilityMatchesParticipationRecord() throws Exception {
        var row = jdbc.queryForMap(
                "SELECT player_id, competition_season_id FROM player_competition_participation LIMIT 1");
        Long playerId = (Long) row.get("player_id");
        Long competitionSeasonId = (Long) row.get("competition_season_id");

        mockMvc.perform(get("/api/v1/players/" + playerId + "/eligibility/competition")
                        .param("competitionSeasonId", competitionSeasonId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true));

        mockMvc.perform(get("/api/v1/players/" + playerId + "/eligibility/competition")
                        .param("competitionSeasonId", "999999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(false));
    }

    @Test
    void nationalityEligibilityMatchesPrimaryNationality() throws Exception {
        var row = jdbc.queryForMap("SELECT id, nationality_country_id FROM player LIMIT 1");
        Long playerId = (Long) row.get("id");
        Long countryId = (Long) row.get("nationality_country_id");

        mockMvc.perform(get("/api/v1/players/" + playerId + "/eligibility/nationality")
                        .param("countryId", countryId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.reason").exists());
    }

    @Test
    void nationalityEligibilityReturns404ForMissingPlayer() throws Exception {
        mockMvc.perform(get("/api/v1/players/999999999/eligibility/nationality").param("countryId", "1"))
                .andExpect(status().isNotFound());
    }
}
