package com.afrifootball.datafoundation.bingo.web;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.afrifootball.datafoundation.bingo.entity.BingoChallenge;
import com.afrifootball.datafoundation.bingo.service.BingoChallengeService;
import com.afrifootball.datafoundation.web.AbstractWebIntegrationTest;
import com.jayway.jsonpath.JsonPath;

/**
 * Note: session ids used across multiple requests in a test are read from the API's own
 * JSON responses (via {@link #sessionIdFrom}), not looked up through {@code jdbc}
 * immediately after a MockMvc call - a MockMvc-dispatched request does not share this
 * test's {@code @Transactional} persistence context the way a direct service call does, so
 * a raw JDBC read straight after can race the write. Reads of data set up directly (not
 * through MockMvc), like the fixture queries below, are unaffected.
 */
class BingoControllerIT extends AbstractWebIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private BingoChallengeService challengeService;

    private static long sessionIdFrom(MvcResult result) throws Exception {
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.sessionId")).longValue();
    }

    @Test
    void todayWithoutParticipantReturnsThePuzzleWithoutASession() throws Exception {
        mockMvc.perform(get("/api/v1/bingo/today"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").doesNotExist())
                .andExpect(jsonPath("$.cells", hasSize(16)))
                .andExpect(jsonPath("$.cells[0].promptText").exists());
    }

    @Test
    void todayWithParticipantCreatesASession() throws Exception {
        UUID participant = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/bingo/today").param("participantId", participant.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").exists())
                .andExpect(jsonPath("$.sessionStatus").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.answeredCount").value(0));
    }

    @Test
    void malformedParticipantIdIsRejectedWith400() throws Exception {
        mockMvc.perform(get("/api/v1/bingo/today").param("participantId", "not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Transactional
    void submitAnswerEndToEndThenProgressAndResult() throws Exception {
        // /today always operates on the real current date - using a custom date here would
        // create a cell belonging to a DIFFERENT challenge than the session /today creates.
        BingoChallenge challenge = challengeService.getOrCreateTodaysChallenge();
        Long cellId = jdbc.queryForObject(
                "SELECT id FROM bingo_cell WHERE challenge_id = ? ORDER BY id LIMIT 1", Long.class, challenge.getId());
        Long playerId = jdbc.queryForObject("SELECT id FROM player WHERE verification_status = 'VERIFIED' LIMIT 1", Long.class);
        UUID participant = UUID.randomUUID();

        // Create the session via /today first (same as a real client would), reading the
        // new sessionId back from the response rather than the database (see class javadoc).
        MvcResult todayResult = mockMvc.perform(get("/api/v1/bingo/today").param("participantId", participant.toString()))
                .andExpect(status().isOk())
                .andReturn();
        long sessionId = sessionIdFrom(todayResult);

        mockMvc.perform(post("/api/v1/bingo/sessions/" + sessionId + "/answers")
                        .contentType("application/json")
                        .content("{\"participantId\":\"" + participant + "\",\"cellId\":" + cellId + ",\"playerId\":" + playerId + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cellId").value(cellId))
                .andExpect(jsonPath("$.answeredCount").value(1))
                .andExpect(jsonPath("$.totalCells").value(16));

        mockMvc.perform(get("/api/v1/bingo/sessions/" + sessionId + "/progress").param("participantId", participant.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answeredCount").value(1));

        // Only 1/16 cells answered - not finished yet.
        mockMvc.perform(get("/api/v1/bingo/sessions/" + sessionId + "/result").param("participantId", participant.toString()))
                .andExpect(status().isConflict());
    }

    @Test
    @Transactional
    void submitAnswerValidationErrors() throws Exception {
        UUID participant = UUID.randomUUID();
        MvcResult todayResult = mockMvc.perform(get("/api/v1/bingo/today").param("participantId", participant.toString()))
                .andReturn();
        long sessionId = sessionIdFrom(todayResult);

        // Missing required fields.
        mockMvc.perform(post("/api/v1/bingo/sessions/" + sessionId + "/answers")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(greaterThan(0))));

        // Non-positive ids.
        mockMvc.perform(post("/api/v1/bingo/sessions/" + sessionId + "/answers")
                        .contentType("application/json")
                        .content("{\"participantId\":\"" + participant + "\",\"cellId\":-1,\"playerId\":-1}"))
                .andExpect(status().isBadRequest());

        // Invalid session path variable.
        mockMvc.perform(post("/api/v1/bingo/sessions/0/answers")
                        .contentType("application/json")
                        .content("{\"participantId\":\"" + participant + "\",\"cellId\":1,\"playerId\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void progressAndResultReturn404ForUnknownSession() throws Exception {
        UUID participant = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/bingo/sessions/999999999/progress").param("participantId", participant.toString()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/bingo/sessions/999999999/result").param("participantId", participant.toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void historyIsPaginatedAndEmptyForAFreshParticipant() throws Exception {
        UUID participant = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/bingo/history").param("participantId", participant.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.size").value(20));
    }

    @Test
    void historyRequiresParticipantId() throws Exception {
        mockMvc.perform(get("/api/v1/bingo/history"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historyPageSizeIsClampedToTheConfiguredMaximum() throws Exception {
        UUID participant = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/bingo/history").param("participantId", participant.toString()).param("size", "10000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size", equalTo(100)));
    }
}
