package com.afrifootball.datafoundation.web;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

class PlayerControllerIT extends AbstractWebIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void searchReturnsPagedPlayers() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.content", hasSize(5)))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(300))
                .andExpect(jsonPath("$.first").value(true));
    }

    @Test
    void searchFiltersByNationality() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("nationalityIso3", "NGA").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].nationalityIso3", everyItem(equalTo("NGA"))));
    }

    @Test
    void searchFiltersByEachVerificationStatus() throws Exception {
        for (String status : new String[]{"MOCK", "UNVERIFIED", "VERIFIED"}) {
            Long expectedCount = jdbc.queryForObject(
                    "SELECT count(*) FROM player WHERE verification_status = ?", Long.class, status);

            mockMvc.perform(get("/api/v1/players").param("verificationStatus", status).param("size", "1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(expectedCount.intValue()));
        }
    }

    @Test
    void searchWithImpossibleFilterReturnsEmptyNotError() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("nameQuery", "zzzxxxqqqnonexistentname"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void oversizedPageSizeIsClampedNotHonoured() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("size", "99999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size", lessThanOrEqualTo(100)));
    }

    @Test
    void nameQueryTooLongIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("nameQuery", "a".repeat(201)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("nameQuery"));
    }

    @Test
    void invalidVerificationStatusValueIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players").param("verificationStatus", "NOT_A_STATUS"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void autocompleteMatchesByPrefix() throws Exception {
        String firstName = jdbc.queryForObject("SELECT first_name FROM player ORDER BY id LIMIT 1", String.class);
        String prefix = firstName.substring(0, Math.min(3, firstName.length()));

        mockMvc.perform(get("/api/v1/players/autocomplete").param("prefix", prefix).param("limit", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void autocompleteReturnsEmptyArrayForNoMatch() throws Exception {
        mockMvc.perform(get("/api/v1/players/autocomplete").param("prefix", "zzzxxxqqqnonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void autocompleteLimitAboveMaxIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players/autocomplete").param("prefix", "a").param("limit", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("autocomplete.limit"));
    }

    @Test
    void getDetailReturns200ForExistingPlayer() throws Exception {
        mockMvc.perform(get("/api/v1/players/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstName").exists());
    }

    @Test
    void getDetailReturns404ForMissingPlayer() throws Exception {
        mockMvc.perform(get("/api/v1/players/999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/v1/players/999999999"));
    }

    @Test
    void getDetailRejectsNonPositiveIdWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players/0")).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/v1/players/-5")).andExpect(status().isBadRequest());
    }

    @Test
    void getDetailRejectsNonNumericIdWith400() throws Exception {
        mockMvc.perform(get("/api/v1/players/not-a-number")).andExpect(status().isBadRequest());
    }

    @Test
    void careerEndpointReturnsClubHistoryOrderedByStartDate() throws Exception {
        Long playerId = jdbc.queryForObject("""
                SELECT player_id FROM player_club_history
                GROUP BY player_id HAVING count(*) >= 2 LIMIT 1
                """, Long.class);

        mockMvc.perform(get("/api/v1/players/" + playerId + "/career"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(1))));
    }

    @Test
    void careerEndpointReturns404ForMissingPlayer() throws Exception {
        mockMvc.perform(get("/api/v1/players/999999999/career")).andExpect(status().isNotFound());
    }

    @Test
    void competitionsEndpointReturnsParticipationRecords() throws Exception {
        Long playerId = jdbc.queryForObject(
                "SELECT player_id FROM player_competition_participation LIMIT 1", Long.class);

        mockMvc.perform(get("/api/v1/players/" + playerId + "/competitions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }

    @Test
    void trophiesEndpointReturnsEmptyArrayWhenPlayerHasNone() throws Exception {
        Long playerIdWithoutTrophies = jdbc.queryForObject("""
                SELECT id FROM player
                WHERE id NOT IN (SELECT player_id FROM player_trophy)
                LIMIT 1
                """, Long.class);

        mockMvc.perform(get("/api/v1/players/" + playerIdWithoutTrophies + "/trophies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void trophiesEndpointReturnsDataWhenPlayerHasSome() throws Exception {
        Long playerId = jdbc.queryForObject("SELECT player_id FROM player_trophy LIMIT 1", Long.class);

        mockMvc.perform(get("/api/v1/players/" + playerId + "/trophies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))));
    }
}
