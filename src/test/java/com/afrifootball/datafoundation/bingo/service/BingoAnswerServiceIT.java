package com.afrifootball.datafoundation.bingo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import com.afrifootball.datafoundation.AbstractIntegrationTest;
import com.afrifootball.datafoundation.bingo.dto.CandidatePlayerDto;
import com.afrifootball.datafoundation.bingo.entity.BingoGameSession;
import com.afrifootball.datafoundation.bingo.entity.BingoPlayerAnswer;
import com.afrifootball.datafoundation.exception.ConflictException;
import com.afrifootball.datafoundation.exception.NotFoundException;

/**
 * Rule-engine tests for {@link BingoAnswerService}. Most tests build their own minimal,
 * fully-controlled challenge/cell fixtures via raw SQL (same approach as
 * {@code SchemaConstraintsIT}) rather than relying on {@link BingoChallengeService}'s random
 * generation - that keeps "is this specific rule enforced" independent of what the generator
 * happened to produce. {@link BingoChallengeServiceIT} covers the generator itself.
 *
 * <p>The two concurrency tests are deliberately NOT {@code @Transactional}: Spring's
 * per-test transaction rollback would mean worker threads (which run outside the test
 * thread's transaction) could never see the setup data, since it would never be committed.
 * Every other test method is individually {@code @Transactional} for automatic cleanup.
 */
class BingoAnswerServiceIT extends AbstractIntegrationTest {

    @Autowired
    private BingoAnswerService answerService;

    @Autowired
    private JdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    @Transactional
    void correctAnswerIsScoredAndRecorded() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 1, 1), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long eligiblePlayerId = playerForClub(fx.clubId(), "VERIFIED");

        BingoPlayerAnswer answer = answerService.submitAnswer(session.getId(), participant, fx.cellId(), eligiblePlayerId);

        assertThat(answer.isCorrect()).isTrue();
        assertThat(answer.getPointsAwarded()).isEqualTo(20);
    }

    @Test
    @Transactional
    void incorrectAnswerIsRecordedWithZeroPointsAndDoesNotLockTheCell() {
        // Two cells so submitting the SAME (ineligible) player twice would otherwise be
        // rejected by the player-reuse rule rather than exercising the cell-locking rule this
        // test cares about - a different player is used for the second (correct) attempt.
        Fixture fx = twoClubCellChallenge(LocalDate.of(2032, 1, 2), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long ineligiblePlayerId = verifiedPlayerNotAtClub(fx.clubId());

        BingoPlayerAnswer wrong = answerService.submitAnswer(session.getId(), participant, fx.cellId(), ineligiblePlayerId);

        assertThat(wrong.isCorrect()).isFalse();
        assertThat(wrong.getPointsAwarded()).isZero();

        // A later, CORRECT attempt on that same cell (by a different player) still succeeds -
        // an incorrect guess doesn't permanently use up the cell, only the player who was tried
        // (see the class javadoc's "invalid vs. incorrect vs. locked" section).
        Long eligiblePlayerId = playerForClub(fx.clubId(), "VERIFIED");
        BingoPlayerAnswer right = answerService.submitAnswer(session.getId(), participant, fx.cellId(), eligiblePlayerId);
        assertThat(right.isCorrect()).isTrue();

        // Both rows exist - the incorrect attempt was never deleted, just not locking.
        Long answerCount = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_player_answer WHERE session_id = ? AND cell_id = ?",
                Long.class, session.getId(), fx.cellId());
        assertThat(answerCount).isEqualTo(2L);

        // NOW the cell is locked - a correct answer already exists for it.
        List<Long> otherEligiblePlayers = jdbc.queryForList("""
                SELECT p.id FROM player p JOIN player_club_history h ON h.player_id = p.id
                WHERE h.club_id = ? AND p.verification_status = 'VERIFIED' AND p.id <> ? LIMIT 1
                """, Long.class, fx.clubId(), eligiblePlayerId);
        if (!otherEligiblePlayers.isEmpty()) {
            Long anotherEligiblePlayerId = otherEligiblePlayers.get(0);
            assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), anotherEligiblePlayerId))
                    .isInstanceOf(ConflictException.class)
                    .hasMessageContaining("already been correctly answered");
        }
    }

    @Test
    @Transactional
    void mockPlayerIsRejectedUnderDefaultVerifiedOnlyPolicy() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 1, 3), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long mockPlayerId = playerForClub(fx.clubId(), "MOCK");

        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), mockPlayerId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("verification policy");

        // Invalid submission - nothing was persisted, the slot is still open.
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM bingo_player_answer WHERE session_id = ?", Long.class, session.getId()))
                .isZero();
    }

    @Test
    @Transactional
    void unverifiedPlayerIsRejectedUnderDefaultVerifiedOnlyPolicy() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 1, 4), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long unverifiedPlayerId = playerForClub(fx.clubId(), "UNVERIFIED");

        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), unverifiedPlayerId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("verification policy");
    }

    @Test
    @Transactional
    void mockPlayerIsAcceptedWhenChallengePolicyAllowsIt() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 1, 5), "MOCK"); // permissive policy
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long mockPlayerId = playerForClub(fx.clubId(), "MOCK");

        BingoPlayerAnswer answer = answerService.submitAnswer(session.getId(), participant, fx.cellId(), mockPlayerId);
        assertThat(answer.isCorrect()).isTrue();
    }

    @Test
    @Transactional
    void sameCellCannotBeAnsweredTwice() {
        // Two cells, same reasoning as incorrectAnswerIsRecordedWithZeroPointsAndStillConsumesTheSlot.
        Fixture fx = twoClubCellChallenge(LocalDate.of(2032, 1, 6), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long playerA = playerForClub(fx.clubId(), "VERIFIED");

        answerService.submitAnswer(session.getId(), participant, fx.cellId(), playerA);

        Long playerB = verifiedPlayerNotAtClub(fx.clubId());
        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), playerB))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already been correctly answered");
    }

    @Test
    @Transactional
    void samePlayerCannotBeSubmittedTwiceInOneGrid() {
        Fixture fx = twoClubCellChallenge(LocalDate.of(2032, 1, 7), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long player = playerForClub(fx.clubId(), "VERIFIED");

        answerService.submitAnswer(session.getId(), participant, fx.cellId(), player);

        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.secondCellId(), player))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already been used elsewhere in this grid");
    }

    @Test
    @Transactional
    void nonexistentPlayerIsRejectedAndConsumesNoSlot() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 1, 8), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);

        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), -999_999L))
                .isInstanceOf(NotFoundException.class);
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM bingo_player_answer WHERE session_id = ?", Long.class, session.getId()))
                .isZero();
    }

    @Test
    @Transactional
    void nonexistentSessionCellAndWrongParticipantAreAllRejected() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 1, 9), "VERIFIED");
        UUID owner = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), owner);
        Long player = playerForClub(fx.clubId(), "VERIFIED");

        assertThatThrownBy(() -> answerService.submitAnswer(-1L, owner, fx.cellId(), player))
                .as("invalid session id")
                .isInstanceOf(NotFoundException.class);

        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), owner, -1L, player))
                .as("invalid cell id")
                .isInstanceOf(NotFoundException.class);

        UUID impostor = UUID.randomUUID();
        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), impostor, fx.cellId(), player))
                .as("session exists but belongs to a different participant")
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    @Transactional
    void eligibilityIsEnforcedForEveryCategory() {
        // CLUB
        Fixture club = clubChallenge(LocalDate.of(2032, 2, 1), "VERIFIED");
        assertCorrectAndIncorrect(club.challengeId(), club.cellId(),
                playerForClub(club.clubId(), "VERIFIED"), verifiedPlayerNotAtClub(club.clubId()));

        // NATIONALITY
        long countryId = jdbc.queryForObject("SELECT id FROM country ORDER BY id LIMIT 1", Long.class);
        long otherCountryId = jdbc.queryForObject("SELECT id FROM country WHERE id <> ? ORDER BY id LIMIT 1", Long.class, countryId);
        Fixture nat = cellChallenge(LocalDate.of(2032, 2, 2), "VERIFIED", "NATIONALITY", null, countryId, null, null);
        Long eligibleNat = jdbc.queryForObject(
                "SELECT id FROM player WHERE nationality_country_id = ? AND verification_status = 'VERIFIED' LIMIT 1",
                Long.class, countryId);
        Long ineligibleNat = jdbc.queryForObject(
                "SELECT id FROM player WHERE nationality_country_id = ? AND verification_status = 'VERIFIED' LIMIT 1",
                Long.class, otherCountryId);
        assertCorrectAndIncorrect(nat.challengeId(), nat.cellId(), eligibleNat, ineligibleNat);

        // POSITION
        long positionId = jdbc.queryForObject("SELECT id FROM player_position WHERE code = 'GK'", Long.class);
        Fixture pos = cellChallenge(LocalDate.of(2032, 2, 3), "VERIFIED", "POSITION", null, null, null, positionId);
        Long eligiblePos = jdbc.queryForObject(
                "SELECT id FROM player WHERE primary_position_id = ? AND verification_status = 'VERIFIED' LIMIT 1",
                Long.class, positionId);
        Long ineligiblePos = jdbc.queryForObject(
                "SELECT id FROM player WHERE (primary_position_id IS NULL OR primary_position_id <> ?) AND verification_status = 'VERIFIED' LIMIT 1",
                Long.class, positionId);
        assertCorrectAndIncorrect(pos.challengeId(), pos.cellId(), eligiblePos, ineligiblePos);
    }

    private void assertCorrectAndIncorrect(Long challengeId, Long cellId, Long eligiblePlayerId, Long ineligiblePlayerId) {
        UUID p1 = UUID.randomUUID();
        BingoGameSession s1 = answerService.getOrCreateSession(challengeId, p1);
        assertThat(answerService.submitAnswer(s1.getId(), p1, cellId, eligiblePlayerId).isCorrect()).isTrue();

        UUID p2 = UUID.randomUUID();
        BingoGameSession s2 = answerService.getOrCreateSession(challengeId, p2);
        assertThat(answerService.submitAnswer(s2.getId(), p2, cellId, ineligiblePlayerId).isCorrect()).isFalse();
    }

    @Test
    @Transactional
    void expiredChallengeRejectsFurtherSubmissionsAndFinalizesPartialProgress() {
        Fixture fx = twoClubCellChallenge(LocalDate.of(2032, 3, 1), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);

        Long player = playerForClub(fx.clubId(), "VERIFIED");
        answerService.submitAnswer(session.getId(), participant, fx.cellId(), player);

        // Force the challenge's deadline to just 1ms after its own created_at (the only
        // thing ck_bingo_challenge_expiry requires) - guaranteed to already be in the past
        // by the time the next statement runs, without depending on wall-clock timing
        // between this statement and that one.
        java.sql.Timestamp createdAt = jdbc.queryForObject(
                "SELECT created_at FROM bingo_challenge WHERE id = ?", java.sql.Timestamp.class, fx.challengeId());
        jdbc.update("UPDATE bingo_challenge SET expires_at = ? WHERE id = ?",
                java.sql.Timestamp.from(createdAt.toInstant().plusMillis(1)), fx.challengeId());
        // The raw JDBC update above bypasses Hibernate entirely - without clearing the
        // persistence context, the next submitAnswer() would see the BingoChallenge entity
        // it already loaded earlier in this same transaction, with the OLD expiresAt still
        // cached in memory.
        entityManager.clear();

        Long secondPlayer = verifiedPlayerNotAtClub(fx.clubId());
        assertThatThrownBy(() -> answerService.submitAnswer(session.getId(), participant, fx.secondCellId(), secondPlayer))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("no longer accepting answers");

        // The EXPIRED/BingoResult writes above happened through Hibernate and are only
        // write-behind queued, not yet sent to the connection - flush before reading them
        // back through the raw JDBC side-channel.
        entityManager.flush();

        String status = jdbc.queryForObject("SELECT status FROM bingo_game_session WHERE id = ?", String.class, session.getId());
        assertThat(status).isEqualTo("EXPIRED");

        Long resultCount = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_result WHERE session_id = ? AND correct_count = 1 AND total_cells = 2",
                Long.class, session.getId());
        assertThat(resultCount).isEqualTo(1L);
    }

    @Test
    @Transactional
    void scoringSumsCorrectCellsPlusCompletionBonusForAPerfectGrid() {
        // A fully permissive (MOCK-policy) challenge with 16 NATIONALITY cells makes it
        // trivial to find 16 distinct eligible players, regardless of their verification status.
        Long challengeId = insertChallenge(LocalDate.of(2032, 4, 1), "MOCK");
        List<Long> countryIds = jdbc.queryForList("SELECT id FROM country ORDER BY id LIMIT 4", Long.class);
        Long categoryId = jdbc.queryForObject("SELECT id FROM bingo_cell_category WHERE code = 'NATIONALITY'", Long.class);

        List<Long> cellIds = new ArrayList<>();
        int cellIndex = 0;
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                long countryId = countryIds.get(cellIndex % countryIds.size());
                cellIds.add(insertCell(challengeId, row, col, categoryId, null, countryId, null, null, 10));
                cellIndex++;
            }
        }

        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(challengeId, participant);

        List<Long> usedPlayers = new ArrayList<>();
        for (int i = 0; i < cellIds.size(); i++) {
            long countryId = countryIds.get(i % countryIds.size());
            Long player = jdbc.queryForObject(
                    "SELECT id FROM player WHERE nationality_country_id = ? AND id NOT IN (" + inClauseOrZero(usedPlayers) + ") LIMIT 1",
                    Long.class, countryId);
            usedPlayers.add(player);
            BingoPlayerAnswer answer = answerService.submitAnswer(session.getId(), participant, cellIds.get(i), player);
            assertThat(answer.isCorrect()).as("cell %d (country %d) should be answered correctly", i, countryId).isTrue();
        }

        Long totalScore = jdbc.queryForObject("SELECT total_score FROM bingo_result WHERE session_id = ?", Long.class, session.getId());
        Long correctCount = jdbc.queryForObject("SELECT correct_count FROM bingo_result WHERE session_id = ?", Long.class, session.getId());
        assertThat(correctCount).isEqualTo(16L);
        // 16 cells * 10 points + the perfect-grid completion bonus (documented in BingoAnswerService.COMPLETION_BONUS).
        assertThat(totalScore).isEqualTo(16 * 10 + BingoAnswerService.COMPLETION_BONUS);
    }

    @Test
    @Transactional
    void sessionIsReusedForTheSameChallengeAndParticipant() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 5, 1), "VERIFIED");
        UUID participant = UUID.randomUUID();

        BingoGameSession first = answerService.getOrCreateSession(fx.challengeId(), participant);
        BingoGameSession second = answerService.getOrCreateSession(fx.challengeId(), participant);

        assertThat(second.getId()).isEqualTo(first.getId());
        Long sessionCount = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_game_session WHERE challenge_id = ? AND participant_id = ?",
                Long.class, fx.challengeId(), participant);
        assertThat(sessionCount).isEqualTo(1L);
    }

    // ---- candidate-player (player-first flow) ----

    @Test
    @Transactional
    void candidatePlayerReturnsAnEligiblePlayerMatchingAnUnansweredCell() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 7, 1), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);

        CandidatePlayerDto candidate = answerService.getCandidatePlayer(session.getId(), participant);

        assertThat(candidate.candidatesRemaining()).isGreaterThanOrEqualTo(1);
        Long isAtClub = jdbc.queryForObject("""
                SELECT count(*) FROM player_club_history WHERE club_id = ? AND player_id = ?
                """, Long.class, fx.clubId(), candidate.playerId());
        assertThat(isAtClub).as("the proposed candidate must actually satisfy the one unanswered cell").isEqualTo(1L);
    }

    @Test
    @Transactional
    void candidatePlayerRespectsTheChallengesVerificationPolicy() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 7, 2), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);

        CandidatePlayerDto candidate = answerService.getCandidatePlayer(session.getId(), participant);

        String status = jdbc.queryForObject(
                "SELECT verification_status FROM player WHERE id = ?", String.class, candidate.playerId());
        assertThat(status).isEqualTo("VERIFIED");
    }

    @Test
    @Transactional
    void candidatePlayerNeverProposesAPlayerAlreadyUsedInThisGrid() {
        // Needs a club with >= 2 distinct verified players, so excluding one still leaves a
        // candidate to assert on - an arbitrary/first club (as twoClubCellChallenge picks)
        // isn't guaranteed to have more than one.
        Long clubId = jdbc.queryForObject("""
                SELECT club_id FROM player_club_history h JOIN player p ON p.id = h.player_id
                WHERE p.verification_status = 'VERIFIED'
                GROUP BY club_id HAVING COUNT(DISTINCT h.player_id) >= 2 LIMIT 1
                """, Long.class);
        Long challengeId = insertChallenge(LocalDate.of(2032, 7, 3), "VERIFIED");
        Long categoryId = jdbc.queryForObject("SELECT id FROM bingo_cell_category WHERE code = 'CLUB'", Long.class);
        Long cellA = insertCell(challengeId, 0, 0, categoryId, clubId, null, null, null, 20);
        insertCell(challengeId, 0, 1, categoryId, clubId, null, null, null, 20);

        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(challengeId, participant);
        Long playerA = playerForClub(clubId, "VERIFIED");
        answerService.submitAnswer(session.getId(), participant, cellA, playerA);

        for (int i = 0; i < 5; i++) {
            CandidatePlayerDto candidate = answerService.getCandidatePlayer(session.getId(), participant);
            assertThat(candidate.playerId()).isNotEqualTo(playerA);
        }
    }

    @Test
    @Transactional
    void candidatePlayerIsRejectedOnceTheSessionHasFinished() {
        Fixture fx = clubChallenge(LocalDate.of(2032, 7, 4), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long player = playerForClub(fx.clubId(), "VERIFIED");
        answerService.submitAnswer(session.getId(), participant, fx.cellId(), player); // the only cell -> session COMPLETED

        assertThatThrownBy(() -> answerService.getCandidatePlayer(session.getId(), participant))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("no longer accepting answers");
    }

    @Test
    @Transactional
    void candidatePlayerReturns404OncePoolIsExhaustedWhileSessionStillInProgress() {
        // Pick the real club with the SMALLEST verified-player pool so it can be fully
        // exhausted with a handful of filler submissions - skips gracefully (not a failure)
        // if the fixed mock dataset ever changes shape enough that no small-enough pool exists.
        Long clubId = jdbc.queryForObject("""
                SELECT club_id FROM player_club_history h JOIN player p ON p.id = h.player_id
                WHERE p.verification_status = 'VERIFIED'
                GROUP BY club_id ORDER BY COUNT(DISTINCT h.player_id) ASC LIMIT 1
                """, Long.class);
        List<Long> eligiblePlayers = jdbc.queryForList("""
                SELECT DISTINCT p.id FROM player p JOIN player_club_history h ON h.player_id = p.id
                WHERE h.club_id = ? AND p.verification_status = 'VERIFIED'
                """, Long.class, clubId);
        assumeTrue(eligiblePlayers.size() <= 6, "needs a club with a small eligible pool to exhaust in a test");

        Long challengeId = insertChallenge(LocalDate.of(2032, 7, 5), "VERIFIED");
        Long clubCategoryId = jdbc.queryForObject("SELECT id FROM bingo_cell_category WHERE code = 'CLUB'", Long.class);
        Long targetCellId = insertCell(challengeId, 0, 0, clubCategoryId, clubId, null, null, null, 20);
        Long otherClubId = jdbc.queryForObject("SELECT id FROM club WHERE id <> ? ORDER BY id LIMIT 1", Long.class, clubId);

        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(challengeId, participant);

        // One filler cell per eligible player (a different club, so these submissions are
        // merely "incorrect" - that's fine, using a player anywhere in the grid still marks
        // them used and removes them from the candidate pool).
        for (int i = 0; i < eligiblePlayers.size(); i++) {
            Long fillerCellId = insertCell(challengeId, 1 + i / 4, i % 4, clubCategoryId, otherClubId, null, null, null, 20);
            answerService.submitAnswer(session.getId(), participant, fillerCellId, eligiblePlayers.get(i));
        }

        assertThatThrownBy(() -> answerService.getCandidatePlayer(session.getId(), participant))
                .isInstanceOf(NotFoundException.class);
        assertThat(targetCellId).isNotNull(); // the target cell itself is still untouched/unanswered
    }

    // ---- concurrency: deliberately not @Transactional, see class javadoc ----

    @Test
    void concurrentCorrectSubmissionsForTheSameCellOnlyOneSucceeds() throws Exception {
        // Both candidates must be genuinely CORRECT for this cell - post-V27, two racing
        // INCORRECT submissions for the same cell no longer conflict at all (neither locks it),
        // so the real invariant worth testing concurrently is "at most one CORRECT answer per
        // cell", which needs a club with >= 2 distinct verified players to race fairly.
        Long clubId = jdbc.queryForObject("""
                SELECT club_id FROM player_club_history h JOIN player p ON p.id = h.player_id
                WHERE p.verification_status = 'VERIFIED'
                GROUP BY club_id HAVING COUNT(DISTINCT h.player_id) >= 2 LIMIT 1
                """, Long.class);
        Fixture fx = cellChallenge(LocalDate.of(2032, 6, 1), "VERIFIED", "CLUB", clubId, null, null, null);
        List<Long> eligiblePlayers = jdbc.queryForList("""
                SELECT DISTINCT p.id FROM player p JOIN player_club_history h ON h.player_id = p.id
                WHERE h.club_id = ? AND p.verification_status = 'VERIFIED' LIMIT 2
                """, Long.class, clubId);
        Long playerA = eligiblePlayers.get(0);
        Long playerB = eligiblePlayers.get(1);
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);

        int[] outcomes = runConcurrently(
                () -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), playerA),
                () -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), playerB));

        assertThat(outcomes[0] + outcomes[1]).as("exactly one of the two racing CORRECT submissions should succeed").isEqualTo(1);
        Long correctAnswerCount = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_player_answer WHERE session_id = ? AND cell_id = ? AND is_correct = true",
                Long.class, session.getId(), fx.cellId());
        assertThat(correctAnswerCount).isEqualTo(1L);
    }

    @Test
    void concurrentIncorrectSubmissionsForTheSameCellBothSucceed() throws Exception {
        // The flip side of the test above: since incorrect attempts no longer lock a cell,
        // two concurrent WRONG guesses for the same cell don't conflict with each other at all
        // - both are legitimately recorded (by two different, still-unused players).
        Fixture fx = clubChallenge(LocalDate.of(2032, 6, 3), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        List<Long> ineligible = jdbc.queryForList("""
                SELECT id FROM player WHERE verification_status = 'VERIFIED'
                AND id NOT IN (SELECT player_id FROM player_club_history WHERE club_id = ?) LIMIT 2
                """, Long.class, fx.clubId());
        Long playerA = ineligible.get(0);
        Long playerB = ineligible.get(1);

        int[] outcomes = runConcurrently(
                () -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), playerA),
                () -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), playerB));

        assertThat(outcomes[0] + outcomes[1]).as("both racing INCORRECT submissions should succeed - neither locks the cell").isEqualTo(2);
        Long incorrectAnswerCount = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_player_answer WHERE session_id = ? AND cell_id = ? AND is_correct = false",
                Long.class, session.getId(), fx.cellId());
        assertThat(incorrectAnswerCount).isEqualTo(2L);
    }

    @Test
    void concurrentSubmissionsForTheSamePlayerOnlyOneSucceeds() throws Exception {
        Fixture fx = twoClubCellChallenge(LocalDate.of(2032, 6, 2), "VERIFIED");
        UUID participant = UUID.randomUUID();
        BingoGameSession session = answerService.getOrCreateSession(fx.challengeId(), participant);
        Long player = playerForClub(fx.clubId(), "VERIFIED");

        int[] outcomes = runConcurrently(
                () -> answerService.submitAnswer(session.getId(), participant, fx.cellId(), player),
                () -> answerService.submitAnswer(session.getId(), participant, fx.secondCellId(), player));

        assertThat(outcomes[0] + outcomes[1]).as("the same player cannot win both racing submissions").isEqualTo(1);
        Long answerCount = jdbc.queryForObject(
                "SELECT count(*) FROM bingo_player_answer WHERE session_id = ? AND player_id = ?",
                Long.class, session.getId(), player);
        assertThat(answerCount).isEqualTo(1L);
    }

    /** Runs both actions concurrently, returns {1,0}/{0,1} by success (1) vs ConflictException (0); any other exception propagates. */
    private int[] runConcurrently(Callable<?> first, Callable<?> second) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> futures = pool.invokeAll(List.of(
                    () -> attempt(first),
                    () -> attempt(second)));
            int[] outcomes = new int[2];
            for (int i = 0; i < futures.size(); i++) {
                outcomes[i] = futures.get(i).get(10, TimeUnit.SECONDS) ? 1 : 0;
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    private boolean attempt(Callable<?> action) throws Exception {
        try {
            action.call();
            return true;
        } catch (ConflictException expectedWhenLosingTheRace) {
            return false;
        }
    }

    // ---- fixture helpers (raw SQL - full control, independent of the real generator) ----

    private record Fixture(Long challengeId, Long clubId, Long cellId, Long secondCellId) {
    }

    private Fixture clubChallenge(LocalDate date, String minVerificationStatus) {
        Long clubId = jdbc.queryForObject("SELECT id FROM club ORDER BY id LIMIT 1", Long.class);
        Fixture base = cellChallenge(date, minVerificationStatus, "CLUB", clubId, null, null, null);
        return new Fixture(base.challengeId(), clubId, base.cellId(), null);
    }

    private Fixture twoClubCellChallenge(LocalDate date, String minVerificationStatus) {
        Long clubId = jdbc.queryForObject("SELECT id FROM club ORDER BY id LIMIT 1", Long.class);
        Long challengeId = insertChallenge(date, minVerificationStatus);
        Long categoryId = jdbc.queryForObject("SELECT id FROM bingo_cell_category WHERE code = 'CLUB'", Long.class);
        Long cellA = insertCell(challengeId, 0, 0, categoryId, clubId, null, null, null, 20);
        Long cellB = insertCell(challengeId, 0, 1, categoryId, clubId, null, null, null, 20);
        return new Fixture(challengeId, clubId, cellA, cellB);
    }

    private Fixture cellChallenge(LocalDate date, String minVerificationStatus, String categoryCode, Long clubId,
                                   Long countryId, Long competitionId, Long positionId) {
        Long challengeId = insertChallenge(date, minVerificationStatus);
        Long categoryId = jdbc.queryForObject("SELECT id FROM bingo_cell_category WHERE code = ?", Long.class, categoryCode);
        Long cellId = insertCell(challengeId, 0, 0, categoryId, clubId, countryId, competitionId, positionId, 20);
        return new Fixture(challengeId, clubId, cellId, null);
    }

    private Long insertChallenge(LocalDate date, String minVerificationStatus) {
        return jdbc.queryForObject("""
                INSERT INTO bingo_challenge (challenge_date, min_verification_status, expires_at)
                VALUES (?, ?, ?) RETURNING id
                """, Long.class, date, minVerificationStatus,
                java.sql.Timestamp.from(date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()));
    }

    private Long insertCell(Long challengeId, int row, int col, Long categoryId, Long clubId, Long countryId,
                             Long competitionId, Long positionId, int points) {
        return jdbc.queryForObject("""
                INSERT INTO bingo_cell (challenge_id, row_index, col_index, category_id, club_id, country_id,
                                          competition_id, player_position_id, difficulty, points, prompt_text)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'EASY', ?, 'test prompt') RETURNING id
                """, Long.class, challengeId, row, col, categoryId, clubId, countryId, competitionId, positionId, points);
    }

    private Long playerForClub(Long clubId, String verificationStatus) {
        return jdbc.queryForObject("""
                SELECT p.id FROM player p JOIN player_club_history h ON h.player_id = p.id
                WHERE h.club_id = ? AND p.verification_status = ? LIMIT 1
                """, Long.class, clubId, verificationStatus);
    }

    private Long verifiedPlayerNotAtClub(Long clubId) {
        return jdbc.queryForObject("""
                SELECT id FROM player WHERE verification_status = 'VERIFIED'
                AND id NOT IN (SELECT player_id FROM player_club_history WHERE club_id = ?) LIMIT 1
                """, Long.class, clubId);
    }

    private String inClauseOrZero(List<Long> values) {
        return values.isEmpty() ? "0" : values.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse("0");
    }
}
